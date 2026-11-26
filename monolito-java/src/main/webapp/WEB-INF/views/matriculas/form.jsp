<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Cadastro de matrícula | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Matriculas</span><h1>${empty form.id ? 'Novo cadastro' : 'Editar cadastro'}</h1><p class="subtitle">Vincule o estudante a um curso e acompanhe sua situação.</p></div><a class="text-link" href="${fn:escapeXml(matriculasUrl)}">&larr; Voltar à lista</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form class="editor" method="post" action="${fn:escapeXml(matriculasUrl)}">
  <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
  <input type="hidden" name="acao" value="salvar">
  <input type="hidden" name="id" value="${fn:escapeXml(form.id)}">
  <p class="form-note">Campos com <span aria-hidden="true">*</span> são obrigatórios.</p>
  <c:if test="${empty alunos or empty cursos}"><div class="alert" role="status">Cadastre pelo menos um aluno e um curso antes de criar uma matrícula.</div></c:if>
  <label for="alunoId">Aluno <span>*</span></label>
  <select id="alunoId" name="alunoId" required><option value="">Selecione um aluno</option><c:forEach items="${alunos}" var="a"><option value="${fn:escapeXml(a.id)}" ${form.alunoId eq a.id.toString() ? 'selected' : ''}><c:out value="${a.nome}" /><c:if test="${not a.ativo}"> (inativo)</c:if></option></c:forEach></select>
  <label for="cursoId">Curso <span>*</span></label>
  <select id="cursoId" name="cursoId" required><option value="">Selecione um curso</option><c:forEach items="${cursos}" var="x"><option value="${fn:escapeXml(x.id)}" ${form.cursoId eq x.id.toString() ? 'selected' : ''}><c:out value="${x.nome}" /><c:if test="${not x.ativo}"> (inativo)</c:if></option></c:forEach></select>
  <div class="form-grid">
    <div><label for="dataMatricula">Data da matrícula <span>*</span></label><input id="dataMatricula" name="dataMatricula" required type="date" min="1000-01-01" max="${fn:escapeXml(dateToday)}" value="${fn:escapeXml(form.dataMatricula)}"></div>
    <div><label for="status">Status <span>*</span></label><select id="status" name="status" required><c:forEach items="${statusOptions}" var="st"><option value="${fn:escapeXml(st)}" ${form.status eq st.toString() ? 'selected' : ''}><c:out value="${st}" /></option></c:forEach></select></div>
  </div>
  <p class="field-note">Uma matrícula ativa exige aluno e curso ativos, além de uma vaga disponível.</p>
  <label for="observacao">Observação</label>
  <textarea id="observacao" name="observacao" maxlength="500"><c:out value="${form.observacao}" /></textarea>
  <div class="form-actions"><button type="submit">Salvar</button><a class="btn secondary" href="${fn:escapeXml(matriculasUrl)}">Cancelar</a></div>
</form>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
