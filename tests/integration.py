#!/usr/bin/env python3
"""Testes de integração HTTP usando somente a biblioteca padrão do Python.

Execute contra um banco exclusivo para testes. Cada caso remove apenas os
registros que criou, inclusive quando uma asserção falha.
"""

import argparse
from concurrent.futures import ThreadPoolExecutor
import json
import secrets
import sys
import unittest
from urllib.error import HTTPError
from urllib.request import Request, urlopen


BASE_URL = "http://127.0.0.1:8080"


def valid_cpf():
    digits = [secrets.randbelow(10) for _ in range(9)]
    if len(set(digits)) == 1:
        digits[0] = (digits[0] + 1) % 10
    for length in (9, 10):
        remainder = sum(n * (length + 1 - i) for i, n in enumerate(digits)) % 11
        digits.append(0 if remainder < 2 else 11 - remainder)
    return "".join(map(str, digits))


def request(method, path, data=None, *, raw=None, content_type="application/json"):
    body = raw if raw is not None else (
        json.dumps(data, ensure_ascii=False).encode() if data is not None else None
    )
    headers = {"Accept": "application/json"}
    if body is not None:
        headers["Content-Type"] = content_type
    req = Request(BASE_URL + path, data=body, headers=headers, method=method)
    try:
        response = urlopen(req, timeout=15)
    except HTTPError as error:
        response = error
    with response:
        payload = response.read()
        parsed = json.loads(payload) if payload else None
        return response.status, parsed, response.headers


class ApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        status, payload, _ = request("GET", "/health/ready")
        if status != 200:
            raise RuntimeError(f"API/banco não disponíveis: HTTP {status}: {payload}")

    def setUp(self):
        self.resources = []
        self.tag = secrets.token_hex(6)

    def tearDown(self):
        failures = []
        # Matrículas sempre antes de seus pais, independentemente da criação.
        for resource, record_id in sorted(
            self.resources, key=lambda item: item[0] == "matriculas", reverse=True
        ):
            try:
                status, payload, _ = request("DELETE", f"/api/{resource}/{record_id}")
                if status not in (204, 404):
                    failures.append(f"{resource}/{record_id}: {status} {payload}")
            except Exception as error:
                failures.append(f"{resource}/{record_id}: {error}")
        self.assertFalse(failures, "Falha ao limpar fixtures: " + "; ".join(failures))

    def expect(self, method, path, status, data=None, **kwargs):
        actual, payload, headers = request(method, path, data, **kwargs)
        parts = path.split("?")[0].split("/")
        if (method == "POST" and actual == 201 and len(parts) == 3
                and parts[1] == "api" and isinstance(payload, dict)
                and isinstance(payload.get("data"), dict) and payload["data"].get("id")):
            self.resources.append((parts[2], payload["data"]["id"]))
        self.assertEqual(actual, status, f"{method} {path}: {payload}")
        if status == 204:
            self.assertIsNone(payload)
        else:
            self.assertIn("application/json", headers.get("Content-Type", ""))
            if status >= 400:
                self.assertIn("error", payload)
                self.assertIsInstance(payload["error"]["code"], str)
                self.assertIsInstance(payload["error"]["message"], str)
        return payload, headers

    def create(self, resource, data):
        status, payload, headers = request("POST", f"/api/{resource}", data)
        # Track before assertions so unexpected successful responses are cleaned.
        if isinstance(payload, dict) and isinstance(payload.get("data"), dict):
            record_id = payload["data"].get("id")
            if record_id:
                self.resources.append((resource, record_id))
        self.assertEqual(status, 201, str(payload))
        record = payload["data"]
        self.assertIsInstance(record["id"], int)
        self.assertTrue(headers.get("Location", "").endswith(f"/api/{resource}/{record['id']}"))
        return record

    def aluno_data(self, **changes):
        data = {
            "nome": f"Aluno Teste {self.tag}", "cpf": valid_cpf(),
            "email": f"{secrets.token_hex(8)}@example.test", "telefone": None,
            "data_nascimento": "2002-05-20", "ativo": True,
        }
        return data | changes

    def curso_data(self, **changes):
        return {
            "nome": f"Curso Teste {self.tag}", "descricao": "Curso de integração",
            "carga_horaria": 40, "vagas": 2, "ativo": True,
        } | changes

    def aluno(self, **changes):
        return self.create("alunos", self.aluno_data(**changes))

    def curso(self, **changes):
        return self.create("cursos", self.curso_data(**changes))

    def matricula_data(self, aluno, curso, **changes):
        return {
            "aluno_id": aluno["id"], "curso_id": curso["id"],
            "data_matricula": "2024-01-15", "status": "ATIVA",
            "observacao": None,
        } | changes

    def matricula(self, aluno, curso, **changes):
        return self.create("matriculas", self.matricula_data(aluno, curso, **changes))

    def test_health(self):
        self.expect("GET", "/health", 200)
        self.expect("GET", "/health/ready", 200)

    def test_protocol_errors(self):
        self.expect("GET", "/nao-existe", 404)
        _, headers = self.expect("POST", "/api/alunos/1", 405, {})
        self.assertIn("GET", headers.get("Allow", ""))
        self.expect("POST", "/api/alunos", 400, raw=b'{"nome":')
        self.expect("POST", "/api/alunos", 400, raw=b"")
        self.expect("POST", "/api/alunos", 400, raw=b"[]")
        self.expect("POST", "/api/alunos", 415, raw=b"nome=Maria", content_type="text/plain")

    def test_student_crud_and_normalization(self):
        cpf = valid_cpf()
        formatted = f"{cpf[:3]}.{cpf[3:6]}.{cpf[6:9]}-{cpf[9:]}"
        original = self.aluno_data(cpf=formatted, nome="  Aluna Integração  ")
        aluno = self.create("alunos", original)
        self.assertEqual(aluno["cpf"], cpf)
        self.assertEqual(aluno["nome"], "Aluna Integração")
        self.assertIs(aluno["ativo"], True)
        path = f"/api/alunos/{aluno['id']}"
        got, _ = self.expect("GET", path, 200)
        self.assertEqual(got["data"]["id"], aluno["id"])
        updated, _ = self.expect("PUT", path, 200, original | {"nome": "Nome alterado", "ativo": False})
        self.assertEqual(updated["data"]["nome"], "Nome alterado")
        self.assertIs(updated["data"]["ativo"], False)
        patched, _ = self.expect("PATCH", path, 200, {"telefone": "34999990000", "ativo": True})
        self.assertEqual(patched["data"]["telefone"], "34999990000")
        self.assertEqual(patched["data"]["nome"], "Nome alterado")
        self.expect("DELETE", path, 204)
        self.expect("GET", path, 404)

    def test_student_validation(self):
        cases = [
            {"cpf": "11111111111"}, {"cpf": "123"}, {"email": "invalido"},
            {"data_nascimento": "2025-02-30"}, {"data_nascimento": "2999-01-01"},
            {"nome": " "}, {"nome": "a" * 121}, {"ativo": "false"},
            {"nome": []}, {"desconhecido": 123},
        ]
        for changes in cases:
            with self.subTest(changes=changes):
                self.expect("POST", "/api/alunos", 422, self.aluno_data(**changes))
        self.expect("POST", "/api/alunos", 422, {})

    def test_student_uniqueness_and_rollback(self):
        original = self.aluno_data()
        first = self.create("alunos", original)
        second = self.aluno()
        self.expect("POST", "/api/alunos", 409, original | {"email": "duplicate-cpf@example.test"})
        self.expect("POST", "/api/alunos", 409, original | {"cpf": valid_cpf()})
        path = f"/api/alunos/{second['id']}"
        self.expect("PATCH", path, 409, {"email": first["email"], "nome": "Não deve persistir"})
        current, _ = self.expect("GET", path, 200)
        self.assertEqual(current["data"]["nome"], second["nome"])

    def test_course_crud(self):
        original = self.curso_data()
        course = self.create("cursos", original)
        path = f"/api/cursos/{course['id']}"
        self.expect("GET", path, 200)
        updated, _ = self.expect("PUT", path, 200, original | {"nome": "Curso editado", "vagas": 3})
        self.assertEqual(updated["data"]["vagas"], 3)
        patched, _ = self.expect("PATCH", path, 200, {"descricao": None})
        self.assertIsNone(patched["data"]["descricao"])
        self.assertEqual(patched["data"]["nome"], "Curso editado")
        self.expect("DELETE", path, 204)
        self.expect("GET", path, 404)

    def test_course_validation(self):
        for changes in ({"vagas": -1}, {"vagas": "2"}, {"vagas": True},
                        {"carga_horaria": 0}, {"carga_horaria": 2.5}, {"ativo": 1}):
            with self.subTest(changes=changes):
                self.expect("POST", "/api/cursos", 422, self.curso_data(**changes))

    def test_zero_capacity_is_valid_but_blocks_active_enrollment(self):
        aluno, curso = self.aluno(), self.curso(vagas=0)
        self.assertEqual(curso["vagas"], 0)
        self.expect("POST", "/api/matriculas", 409, self.matricula_data(aluno, curso))

    def test_put_requires_full_resource_patch_rejects_empty_and_unknown(self):
        for resource, record in (("alunos", self.aluno()), ("cursos", self.curso())):
            path = f"/api/{resource}/{record['id']}"
            self.expect("PUT", path, 422, {"nome": "Incompleto"})
            self.expect("PATCH", path, 422, {})
            self.expect("PATCH", path, 422, {"id": 123})

    def test_put_resets_optional_fields(self):
        data = self.aluno_data(telefone="34999990000", ativo=False)
        aluno = self.create("alunos", data)
        required = {key: data[key] for key in ("nome", "cpf", "email", "data_nascimento")}
        result, _ = self.expect("PUT", f"/api/alunos/{aluno['id']}", 200, required)
        self.assertIsNone(result["data"]["telefone"])
        self.assertIs(result["data"]["ativo"], True)
        course = self.curso(ativo=False)
        course_fields = {key: course[key] for key in ("nome", "carga_horaria", "vagas")}
        result, _ = self.expect("PUT", f"/api/cursos/{course['id']}", 200, course_fields)
        self.assertIsNone(result["data"]["descricao"])
        self.assertIs(result["data"]["ativo"], True)

    def test_pagination_all_entities(self):
        aluno, curso = self.aluno(), self.curso()
        self.matricula(aluno, curso)
        for resource in ("alunos", "cursos", "matriculas"):
            payload, _ = self.expect("GET", f"/api/{resource}?page=1&per_page=1", 200)
            self.assertLessEqual(len(payload["data"]), 1)
            self.assertEqual(payload["meta"]["page"], 1)
            self.assertEqual(payload["meta"]["per_page"], 1)
            self.assertGreaterEqual(payload["meta"]["total"], 1)
            empty, _ = self.expect("GET", f"/api/{resource}?page=999999&per_page=1", 200)
            self.assertEqual(empty["data"], [])
        for query in ("page=0", "page=-1", "per_page=101", "per_page=nope", "page[]=1"):
            self.expect("GET", f"/api/alunos?{query}", 422)

    def test_enrollment_crud(self):
        aluno, curso = self.aluno(), self.curso()
        enrollment = self.matricula(aluno, curso)
        path = f"/api/matriculas/{enrollment['id']}"
        got, _ = self.expect("GET", path, 200)
        self.assertEqual(got["data"]["aluno_id"], aluno["id"])
        updated, _ = self.expect("PUT", path, 200, self.matricula_data(aluno, curso, status="CONCLUIDA"))
        self.assertEqual(updated["data"]["status"], "CONCLUIDA")
        patched, _ = self.expect("PATCH", path, 200, {"observacao": "Concluído com êxito"})
        self.assertEqual(patched["data"]["observacao"], "Concluído com êxito")
        self.assertEqual(patched["data"]["status"], "CONCLUIDA")
        self.expect("PUT", path, 422, {"status": "ATIVA"})
        self.expect("DELETE", path, 204)
        self.expect("GET", path, 404)

    def test_enrollment_validation(self):
        aluno, curso = self.aluno(), self.curso()
        for changes in ({"status": "DESCONHECIDO"}, {"aluno_id": "1"},
                        {"curso_id": 0}, {"data_matricula": "2026-02-30"},
                        {"observacao": "a" * 501}):
            with self.subTest(changes=changes):
                self.expect("POST", "/api/matriculas", 422, self.matricula_data(aluno, curso, **changes))

    def test_linked_deletions_are_blocked(self):
        aluno, curso = self.aluno(), self.curso()
        enrollment = self.matricula(aluno, curso, status="CANCELADA")
        self.expect("DELETE", f"/api/alunos/{aluno['id']}", 409)
        self.expect("DELETE", f"/api/cursos/{curso['id']}", 409)
        self.expect("DELETE", f"/api/matriculas/{enrollment['id']}", 204)
        self.expect("DELETE", f"/api/alunos/{aluno['id']}", 204)
        self.expect("DELETE", f"/api/cursos/{curso['id']}", 204)

    def test_duplicate_enrollment_even_when_cancelled(self):
        aluno, curso = self.aluno(), self.curso()
        self.matricula(aluno, curso, status="CANCELADA")
        self.expect("POST", "/api/matriculas", 409, self.matricula_data(aluno, curso))

    def test_vacancy_cancellation_reactivation(self):
        first, second, curso = self.aluno(), self.aluno(), self.curso(vagas=1)
        enrollment = self.matricula(first, curso)
        self.expect("POST", "/api/matriculas", 409, self.matricula_data(second, curso))
        self.expect("PATCH", f"/api/matriculas/{enrollment['id']}", 200, {"status": "CANCELADA"})
        self.matricula(second, curso)
        self.expect("PATCH", f"/api/matriculas/{enrollment['id']}", 409, {"status": "ATIVA"})
        original, _ = self.expect("GET", f"/api/matriculas/{enrollment['id']}", 200)
        self.assertEqual(original["data"]["status"], "CANCELADA")

    def test_transfer_to_full_course_rejected_then_success(self):
        first, second = self.aluno(), self.aluno()
        source, target = self.curso(vagas=1), self.curso(vagas=1)
        enrollment = self.matricula(first, source)
        occupied = self.matricula(second, target)
        path = f"/api/matriculas/{enrollment['id']}"
        self.expect("PATCH", path, 409, {"curso_id": target["id"]})
        unchanged, _ = self.expect("GET", path, 200)
        self.assertEqual(unchanged["data"]["curso_id"], source["id"])
        self.expect("PATCH", f"/api/matriculas/{occupied['id']}", 200, {"status": "CONCLUIDA"})
        transferred, _ = self.expect("PATCH", path, 200, {"curso_id": target["id"]})
        self.assertEqual(transferred["data"]["curso_id"], target["id"])
        self.matricula(second, source)

    def test_capacity_cannot_be_reduced_below_active_count(self):
        first, second, curso = self.aluno(), self.aluno(), self.curso(vagas=2)
        self.matricula(first, curso)
        enrollment = self.matricula(second, curso)
        path = f"/api/cursos/{curso['id']}"
        self.expect("PATCH", path, 409, {"vagas": 1})
        self.expect("PATCH", f"/api/matriculas/{enrollment['id']}", 200, {"status": "CANCELADA"})
        reduced, _ = self.expect("PATCH", path, 200, {"vagas": 1})
        self.assertEqual(reduced["data"]["vagas"], 1)

    def test_inactive_entities_block_active_enrollment(self):
        aluno, curso = self.aluno(ativo=False), self.curso()
        self.expect("POST", "/api/matriculas", 409, self.matricula_data(aluno, curso))
        self.expect("PATCH", f"/api/alunos/{aluno['id']}", 200, {"ativo": True})
        self.expect("PATCH", f"/api/cursos/{curso['id']}", 200, {"ativo": False})
        self.expect("POST", "/api/matriculas", 409, self.matricula_data(aluno, curso))

    def test_missing_records(self):
        for resource in ("alunos", "cursos", "matriculas"):
            path = f"/api/{resource}/4294967295"
            self.expect("GET", path, 404)
            self.expect("DELETE", path, 404)
        aluno, curso = self.aluno(), self.curso()
        self.expect("POST", "/api/matriculas", 404,
                    self.matricula_data(aluno, curso, aluno_id=4294967295))
        self.expect("POST", "/api/matriculas", 404,
                    self.matricula_data(aluno, curso, curso_id=4294967295))

    def test_sql_metacharacters_are_data(self):
        nome = "Teste'; DROP TABLE aluno; --"
        aluno = self.aluno(nome=nome)
        result, _ = self.expect("GET", f"/api/alunos/{aluno['id']}", 200)
        self.assertEqual(result["data"]["nome"], nome)
        self.expect("GET", "/api/alunos", 200)

    def test_concurrent_last_vacancy(self):
        students, curso = [self.aluno() for _ in range(4)], self.curso(vagas=1)
        with ThreadPoolExecutor(max_workers=4) as pool:
            responses = list(pool.map(
                lambda student: request("POST", "/api/matriculas", self.matricula_data(student, curso)),
                students,
            ))
        for status, payload, _ in responses:
            if status == 201:
                self.resources.append(("matriculas", payload["data"]["id"]))
        self.assertEqual(sorted(status for status, _, _ in responses), [201, 409, 409, 409], str(responses))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default=BASE_URL, help="URL da API (padrão: %(default)s)")
    args, unittest_args = parser.parse_known_args()
    BASE_URL = args.base_url.rstrip("/")
    unittest.main(argv=[sys.argv[0], *unittest_args], verbosity=2)
