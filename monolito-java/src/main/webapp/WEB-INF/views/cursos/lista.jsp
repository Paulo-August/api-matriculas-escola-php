<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Cursos | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Gestão escolar</span><h1>Cursos</h1><p class="subtitle">Gerencie os cursos, a carga horária e a capacidade de atendimento.</p></div><a class="btn" href="${fn:escapeXml(cursosUrl)}?acao=novo">+ Novo curso</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<c:choose><c:when test="${empty cursos}"><section class="empty-state"><h2>Nenhum registro por aqui</h2><p>Use o botão acima para cadastrar um curso.</p></section></c:when><c:otherwise>
<div class="table-container"><table><caption class="visually-hidden">Lista de cursos cadastrados</caption><thead><tr><th scope="col">Nome</th><th scope="col">Carga horária</th><th scope="col">Vagas totais</th><th scope="col">Situação</th><th scope="col">Ações</th></tr></thead><tbody>
<c:forEach items="${cursos}" var="x">
<tr><td><strong><c:out value="${x.nome}" /></strong></td><td><c:out value="${x.cargaHoraria}" /> h</td><td><c:out value="${x.vagas}" /></td><td><span class="tag ${x.ativo ? 'positive' : 'neutral'}">${x.ativo ? 'Ativo' : 'Inativo'}</span></td><td><div class="row-actions"><c:url var="editUrl" value="/cursos"><c:param name="acao" value="editar" /><c:param name="id" value="${x.id}" /></c:url><a class="text-link" href="${fn:escapeXml(editUrl)}">Editar</a>
<form class="inline-form" method="post" action="${fn:escapeXml(cursosUrl)}" onsubmit="return confirm('Excluir este registro? Esta ação não pode ser desfeita.');"><input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}"><input type="hidden" name="acao" value="excluir"><input type="hidden" name="id" value="${fn:escapeXml(x.id)}"><button class="link-button danger" type="submit">Excluir</button></form></div></td></tr>
</c:forEach></tbody></table></div>
</c:otherwise></c:choose>
<p class="field-note">Registros com matrículas vinculadas não podem ser excluídos. Para impedir novas matrículas ativas, edite o cadastro e desmarque a opção de ativo.</p>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
