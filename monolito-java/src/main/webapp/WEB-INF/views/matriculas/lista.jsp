<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Matrículas | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<div class="top"><div><span class="eyebrow">Gestão escolar</span><h1>Matrículas</h1><p class="subtitle">Acompanhe os vínculos entre estudantes e cursos.</p></div><a class="btn" href="${fn:escapeXml(matriculasUrl)}?acao=novo">+ Nova matrícula</a></div>
<%@ include file="/WEB-INF/views/fragments/messages.jspf" %>
<c:choose><c:when test="${empty matriculas}"><section class="empty-state"><h2>Nenhum registro por aqui</h2><p>Use o botão acima para cadastrar uma matrícula.</p></section></c:when><c:otherwise>
<div class="table-container"><table><caption class="visually-hidden">Lista de matriculas cadastrados</caption><thead><tr><th scope="col">Aluno</th><th scope="col">Curso</th><th scope="col">Data</th><th scope="col">Status</th><th scope="col">Ações</th></tr></thead><tbody>
<c:forEach items="${matriculas}" var="m">
<tr><td><strong><c:out value="${m.aluno.nome}" /></strong></td><td><c:out value="${m.curso.nome}" /></td><td class="nowrap"><c:out value="${m.dataMatricula}" /></td><td><span class="tag"><c:out value="${m.status}" /></span></td><td><div class="row-actions"><c:url var="editUrl" value="/matriculas"><c:param name="acao" value="editar" /><c:param name="id" value="${m.id}" /></c:url><a class="text-link" href="${fn:escapeXml(editUrl)}">Editar</a>
<form class="inline-form" method="post" action="${fn:escapeXml(matriculasUrl)}" onsubmit="return confirm('Excluir este registro? Esta ação não pode ser desfeita.');"><input type="hidden" name="csrfToken" value="${fn:escapeXml(sessionScope.csrfToken)}"><input type="hidden" name="acao" value="excluir"><input type="hidden" name="id" value="${fn:escapeXml(m.id)}"><button class="link-button danger" type="submit">Excluir</button></form></div></td></tr>
</c:forEach></tbody></table></div>
</c:otherwise></c:choose>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
