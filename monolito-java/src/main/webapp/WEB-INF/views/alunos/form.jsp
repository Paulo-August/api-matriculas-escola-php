<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Cadastro de aluno | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Alunos</span><h1>${empty form.id ? 'Novo cadastro' : 'Editar cadastro'}</h1><p class="subtitle">Cadastre os dados de contato e a situação do estudante.</p></div><a class="text-link" href="${fn:escapeXml(alunosUrl)}">&larr; Voltar à lista</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<form class="editor" method="post" action="${fn:escapeXml(alunosUrl)}">
  <input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}">
  <input type="hidden" name="acao" value="salvar">
  <input type="hidden" name="id" value="${fn:escapeXml(form.id)}">
  <p class="form-note">Campos com <span aria-hidden="true">*</span> são obrigatórios.</p>
  <label for="nome">Nome completo <span>*</span></label>
  <input id="nome" name="nome" required minlength="2" maxlength="120" autocomplete="name" value="${fn:escapeXml(form.nome)}">
  <div class="form-grid">
    <div><label for="cpf">CPF <span>*</span></label><input id="cpf" name="cpf" required maxlength="14" inputmode="numeric" placeholder="000.000.000-00" value="${fn:escapeXml(form.cpf)}"></div>
    <div><label for="dataNascimento">Data de nascimento <span>*</span></label><input id="dataNascimento" name="dataNascimento" required type="date" min="1000-01-01" max="${fn:escapeXml(dateToday)}" value="${fn:escapeXml(form.dataNascimento)}"></div>
  </div>
  <label for="email">E-mail <span>*</span></label>
  <input id="email" name="email" required type="email" maxlength="120" autocomplete="email" value="${fn:escapeXml(form.email)}">
  <label for="telefone">Telefone</label>
  <input id="telefone" name="telefone" type="tel" maxlength="20" autocomplete="tel" value="${fn:escapeXml(form.telefone)}">
  <label class="check"><input type="checkbox" name="ativo" value="true" ${form.ativo eq 'true' ? 'checked' : ''}> Aluno ativo</label>
  <div class="form-actions"><button type="submit">Salvar</button><a class="btn secondary" href="${fn:escapeXml(alunosUrl)}">Cancelar</a></div>
</form>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
