<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Alunos | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Gestão escolar</span><h1>Alunos</h1><p class="subtitle">Consulte e atualize os dados dos estudantes.</p></div><a class="btn" href="${fn:escapeXml(alunosUrl)}?acao=novo">+ Novo aluno</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<c:choose><c:when test="${empty alunos}"><section class="empty-state"><h2>Nenhum registro por aqui</h2><p>Use o botão acima para cadastrar um aluno.</p></section></c:when><c:otherwise>
<div class="table-container"><table><caption class="visually-hidden">Lista de alunos cadastrados</caption><thead><tr><th scope="col">Nome</th><th scope="col">CPF</th><th scope="col">E-mail</th><th scope="col">Situação</th><th scope="col">Ações</th></tr></thead><tbody>
<c:forEach items="${alunos}" var="a">
<tr><td><strong><c:out value="${a.nome}" /></strong></td><td class="nowrap"><c:out value="${a.cpf}" /></td><td><c:out value="${a.email}" /></td><td><span class="tag ${a.ativo ? 'positive' : 'neutral'}">${a.ativo ? 'Ativo' : 'Inativo'}</span></td><td><div class="row-actions"><c:url var="editUrl" value="/alunos"><c:param name="acao" value="editar" /><c:param name="id" value="${a.id}" /></c:url><a class="text-link" href="${fn:escapeXml(editUrl)}">Editar</a>
<form class="inline-form" method="post" action="${fn:escapeXml(alunosUrl)}" onsubmit="return confirm('Excluir este registro? Esta ação não pode ser desfeita.');"><input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}"><input type="hidden" name="acao" value="excluir"><input type="hidden" name="id" value="${fn:escapeXml(a.id)}"><button class="link-button danger" type="submit">Excluir</button></form></div></td></tr>
</c:forEach></tbody></table></div>
</c:otherwise></c:choose>
<p class="field-note">Registros com matrículas vinculadas não podem ser excluídos. Para impedir novas matrículas ativas, edite o cadastro e desmarque a opção de ativo.</p>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
