<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Cadastro de curso | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Cursos</span><h1>${empty form.id ? 'Novo cadastro' : 'Editar cadastro'}</h1><p class="subtitle">Organize as informações do curso e sua capacidade de atendimento.</p></div><a class="text-link" href="${fn:escapeXml(cursosUrl)}">&larr; Voltar à lista</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form class="editor" method="post" action="${fn:escapeXml(cursosUrl)}">
  <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
  <input type="hidden" name="acao" value="salvar">
  <input type="hidden" name="id" value="${fn:escapeXml(form.id)}">
  <p class="form-note">Campos com <span aria-hidden="true">*</span> são obrigatórios.</p>
  <label for="nome">Nome do curso <span>*</span></label>
  <input id="nome" name="nome" required minlength="2" maxlength="100" value="${fn:escapeXml(form.nome)}">
  <label for="descricao">Descrição</label>
  <textarea id="descricao" name="descricao" maxlength="500"><c:out value="${form.descricao}" /></textarea>
  <div class="form-grid">
    <div><label for="cargaHoraria">Carga horária (horas) <span>*</span></label><input id="cargaHoraria" name="cargaHoraria" required type="number" min="1" max="100000" step="1" value="${fn:escapeXml(form.cargaHoraria)}"></div>
    <div><label for="vagas">Total de vagas <span>*</span></label><input id="vagas" name="vagas" required type="number" min="0" max="100000" step="1" value="${fn:escapeXml(form.vagas)}"></div>
  </div>
  <p class="field-note">O total de vagas não pode ser menor que a quantidade de matrículas ativas.</p>
  <label class="check"><input type="checkbox" name="ativo" value="true" ${form.ativo eq 'true' ? 'checked' : ''}> Curso ativo</label>
  <div class="form-actions"><button type="submit">Salvar</button><a class="btn secondary" href="${fn:escapeXml(cursosUrl)}">Cancelar</a></div>
</form>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
