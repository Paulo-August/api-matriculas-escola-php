#!/usr/bin/env python3
"""Verifica Java/JSP -> HTTP/JSON -> PHP -> MySQL com formulários e sessão reais."""

import argparse
from html.parser import HTMLParser
from http.cookiejar import CookieJar
import secrets
import sys
import unittest
from urllib.error import HTTPError
from urllib.parse import urlencode, urljoin, urlsplit
from urllib.request import HTTPCookieProcessor, Request, build_opener

import integration as api


WEB_URL = "http://127.0.0.1:8081"


class Forms(HTMLParser):
    """Extrai controles reais, inclusive o token CSRF vinculado à sessão."""

    def __init__(self, html):
        super().__init__(convert_charrefs=True)
        self.forms = []
        self.current = None
        self.textarea = None
        self.select = None
        self.feed(html)

    def handle_starttag(self, tag, attributes):
        attrs = dict(attributes)
        if tag == "form":
            self.current = {
                "action": attrs.get("action", ""),
                "method": attrs.get("method", "get").upper(),
                "fields": {}, "names": set(),
            }
            self.forms.append(self.current)
            return
        if self.current is None or "disabled" in attrs:
            return
        name = attrs.get("name")
        if tag in ("input", "select", "textarea", "button") and name:
            self.current["names"].add(name)
        if tag == "input" and name:
            kind = attrs.get("type", "text").lower()
            if kind in ("checkbox", "radio") and "checked" not in attrs:
                return
            if kind in ("submit", "button", "file", "reset"):
                return
            self.current["fields"][name] = attrs.get("value", "on" if kind == "checkbox" else "")
        elif tag == "textarea" and name:
            self.textarea = name
            self.current["fields"][name] = ""
        elif tag == "select" and name:
            self.select = name
        elif tag == "option" and self.select:
            if self.select not in self.current["fields"] or "selected" in attrs:
                self.current["fields"][self.select] = attrs.get("value", "")

    def handle_endtag(self, tag):
        if tag == "form":
            self.current = None
        elif tag == "textarea":
            self.textarea = None
        elif tag == "select":
            self.select = None

    def handle_data(self, text):
        if self.current is not None and self.textarea:
            self.current["fields"][self.textarea] += text


class SystemTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        status, payload, _ = api.request("GET", "/health/ready")
        if status != 200:
            raise RuntimeError(f"API/banco não disponíveis: {status}: {payload}")

    def setUp(self):
        self.resources = []
        self.tag = secrets.token_hex(8)
        self.browser = build_opener(HTTPCookieProcessor(CookieJar()))

    def tearDown(self):
        failures = []
        for resource, record_id in sorted(
                self.resources, key=lambda item: item[0] == "matriculas", reverse=True):
            try:
                status, payload, _ = api.request("DELETE", f"/api/{resource}/{record_id}")
                if status not in (204, 404):
                    failures.append(f"{resource}/{record_id}: {status}: {payload}")
            except Exception as error:
                failures.append(f"{resource}/{record_id}: {error}")
        self.assertFalse(failures, "Falha ao limpar fixtures: " + "; ".join(failures))

    def web(self, path, data=None, browser=None):
        url = path if path.startswith(("http://", "https://")) else WEB_URL + path
        body = urlencode(data).encode() if data is not None else None
        request = Request(url, data=body, method="POST" if data is not None else "GET")
        if body is not None:
            request.add_header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
        try:
            response = (browser or self.browser).open(request, timeout=20)
        except HTTPError as error:
            response = error
        with response:
            return response.status, response.read().decode("utf-8"), response.url

    def form(self, resource, record_id=None):
        query = "acao=novo" if record_id is None else f"acao=editar&id={record_id}"
        status, html, url = self.web(f"/{resource}?{query}")
        self.assertEqual(status, 200, html[:1500])
        matches = [form for form in Forms(html).forms
                   if form["method"] == "POST" and "csrfToken" in form["fields"]
                   and form["fields"].get("acao", "salvar") != "excluir"]
        self.assertEqual(len(matches), 1, "Formulário de edição não encontrado")
        form = matches[0]
        self.assertTrue(form["fields"]["csrfToken"], "Token CSRF vazio")
        target = urljoin(url, form["action"])
        self.assertEqual(urlsplit(target).netloc, urlsplit(WEB_URL).netloc)
        return form, target

    def submit(self, resource, values, record_id=None, expected=200):
        form, target = self.form(resource, record_id)
        self.assertFalse(set(values) - form["names"], "Campos ausentes no formulário real")
        fields = form["fields"] | values
        # Valores None representam checkbox desmarcado ou controle omitido.
        fields = {key: value for key, value in fields.items() if value is not None}
        status, html, url = self.web(target, fields)
        self.assertEqual(status, expected, html[:2000])
        return html, url

    def all_records(self, resource):
        result = []
        page = 1
        while True:
            status, payload, _ = api.request("GET", f"/api/{resource}?page={page}&per_page=100")
            self.assertEqual(status, 200, str(payload))
            result.extend(payload["data"])
            if page >= payload["meta"]["total_pages"]:
                return result
            page += 1

    def find_created(self, resource, predicate):
        records = [record for record in self.all_records(resource) if predicate(record)]
        for record in records:
            identity = (resource, record["id"])
            if identity not in self.resources:
                self.resources.append(identity)
        self.assertEqual(len(records), 1, f"Cadastro Java não refletiu exatamente uma criação em {resource}")
        return records[0]

    def read_api(self, resource, record_id, expected=200):
        status, payload, _ = api.request("GET", f"/api/{resource}/{record_id}")
        self.assertEqual(status, expected, str(payload))
        return payload["data"] if status == 200 else payload

    def student(self, **changes):
        values = {
            "nome": f"Aluno Web {self.tag}", "cpf": api.valid_cpf(),
            "email": f"{secrets.token_hex(10)}@example.test", "telefone": "34999990000",
            "dataNascimento": "2001-03-12", "ativo": "true",
        } | changes
        try:
            self.submit("alunos", values)
        finally:
            # Mesmo uma resposta inesperada após commit não perde a fixture.
            record = self.find_created("alunos", lambda item: item["email"] == values["email"])
        return record

    def course(self, **changes):
        values = {
            "nome": f"Curso Web {secrets.token_hex(10)}", "descricao": "Curso para teste integrado",
            "cargaHoraria": "40", "vagas": "2", "ativo": "true",
        } | changes
        try:
            self.submit("cursos", values)
        finally:
            record = self.find_created("cursos", lambda item: item["nome"] == values["nome"])
        return record

    def enrollment(self, student, course, **changes):
        values = {
            "alunoId": str(student["id"]), "cursoId": str(course["id"]),
            "dataMatricula": "2024-01-15", "status": "ATIVA", "observacao": "Via monólito",
        } | changes
        try:
            self.submit("matriculas", values)
        finally:
            record = self.find_created("matriculas", lambda item:
                item["aluno_id"] == student["id"] and item["curso_id"] == course["id"])
        return record

    def delete_web(self, resource, record_id, expected=200):
        status, html, url = self.web(f"/{resource}")
        self.assertEqual(status, 200, html[:1500])
        forms = [form for form in Forms(html).forms
                 if form["method"] == "POST" and form["fields"].get("acao") == "excluir"
                 and form["fields"].get("id") == str(record_id)]
        self.assertEqual(len(forms), 1, f"Formulário de exclusão ausente para {resource}/{record_id}")
        self.assertTrue(forms[0]["fields"].get("csrfToken"))
        status, html, _ = self.web(urljoin(url, forms[0]["action"]), forms[0]["fields"])
        self.assertEqual(status, expected, html[:2000])
        return html

    def test_student_create_edit_delete_visible_in_api(self):
        student = self.student()
        self.assertEqual(student["telefone"], "34999990000")
        self.submit("alunos", {"nome": "Aluno Web Editado", "ativo": None}, student["id"])
        updated = self.read_api("alunos", student["id"])
        self.assertEqual(updated["nome"], "Aluno Web Editado")
        self.assertIs(updated["ativo"], False)
        self.delete_web("alunos", student["id"])
        self.read_api("alunos", student["id"], 404)

    def test_course_create_edit_delete_visible_in_api(self):
        course = self.course()
        self.submit("cursos", {"nome": "Curso Web Editado", "vagas": "3", "cargaHoraria": "80"}, course["id"])
        updated = self.read_api("cursos", course["id"])
        self.assertEqual(updated["nome"], "Curso Web Editado")
        self.assertEqual(updated["vagas"], 3)
        self.assertEqual(updated["carga_horaria"], 80)
        self.delete_web("cursos", course["id"])
        self.read_api("cursos", course["id"], 404)

    def test_enrollment_create_edit_delete_visible_in_api(self):
        student, course = self.student(), self.course()
        enrollment = self.enrollment(student, course)
        self.assertEqual(enrollment["status"], "ATIVA")
        self.submit("matriculas", {"status": "CONCLUIDA", "observacao": "Concluída na interface"}, enrollment["id"])
        updated = self.read_api("matriculas", enrollment["id"])
        self.assertEqual(updated["status"], "CONCLUIDA")
        self.assertEqual(updated["observacao"], "Concluída na interface")
        self.delete_web("matriculas", enrollment["id"])
        self.read_api("matriculas", enrollment["id"], 404)

    def test_duplicate_student_error_from_api_is_visible(self):
        original = self.student()
        values = {
            "nome": "Tentativa Duplicada", "cpf": original["cpf"], "email": original["email"],
            "telefone": "", "dataNascimento": "2001-03-12", "ativo": "true",
        }
        try:
            html, _ = self.submit("alunos", values, expected=409)
        finally:
            record = self.find_created("alunos", lambda item: item["cpf"] == original["cpf"])
        self.assertIn("registro", html.lower())
        self.assertEqual(record["nome"], original["nome"])

    def test_capacity_error_from_api_preserves_enrollments(self):
        first, second, course = self.student(), self.student(), self.course(vagas="1")
        self.enrollment(first, course)
        try:
            html, _ = self.submit("matriculas", {
                "alunoId": str(second["id"]), "cursoId": str(course["id"]),
                "dataMatricula": "2024-01-15", "status": "ATIVA", "observacao": "Sem vaga",
            }, expected=409)
        finally:
            matches = [item for item in self.all_records("matriculas") if item["curso_id"] == course["id"]]
            for record in matches:
                identity = ("matriculas", record["id"])
                if identity not in self.resources:
                    self.resources.append(identity)
        self.assertIn("vagas", html.lower())
        self.assertEqual(len(matches), 1)
        self.assertEqual(matches[0]["aluno_id"], first["id"])

    def test_linked_delete_error_is_visible_and_preserves_student(self):
        student, course = self.student(), self.course()
        self.enrollment(student, course)
        html = self.delete_web("alunos", student["id"], expected=409)
        self.assertIn("vínculos", html)
        self.read_api("alunos", student["id"])

    def test_get_delete_is_rejected_without_mutation(self):
        student = self.student()
        status, _, _ = self.web(f"/alunos?acao=excluir&id={student['id']}")
        self.assertEqual(status, 405)
        self.read_api("alunos", student["id"])

    def test_csrf_missing_invalid_and_other_session_are_rejected(self):
        student = self.student()
        form, target = self.form("alunos", student["id"])
        values = form["fields"] | {"nome": "Alteração proibida"}
        no_token = {key: value for key, value in values.items() if key != "csrfToken"}
        for data, browser in ((no_token, self.browser),
                              (values | {"csrfToken": "invalid-token"}, self.browser),
                              (values, build_opener(HTTPCookieProcessor(CookieJar())))):
            status, _, _ = self.web(target, data, browser=browser)
            self.assertEqual(status, 403)
        current = self.read_api("alunos", student["id"])
        self.assertEqual(current["nome"], student["nome"])

    def test_html_escapes_user_content(self):
        injected = "<script>alert('test')</script>"
        student = self.student(nome=injected)
        self.assertEqual(student["nome"], injected)
        status, html, _ = self.web("/alunos")
        self.assertEqual(status, 200)
        self.assertNotIn(injected, html)
        self.assertIn("&lt;script&gt;", html)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--web-url", default=WEB_URL, help="URL do monólito Java")
    parser.add_argument("--api-url", default=api.BASE_URL, help="URL da API PHP")
    args, unittest_args = parser.parse_known_args()
    WEB_URL = args.web_url.rstrip("/")
    api.BASE_URL = args.api_url.rstrip("/")
    unittest.main(argv=[sys.argv[0], *unittest_args], verbosity=2)
