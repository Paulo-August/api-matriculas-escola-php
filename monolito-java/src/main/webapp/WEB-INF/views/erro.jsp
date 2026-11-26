<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Não foi possível concluir | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<section class="error-page"><span class="eyebrow">Solicitação não concluída</span><h1>Precisamos de mais um passo.</h1><p><c:out value="${empty erro ? 'Não foi possível processar a solicitação. Tente novamente.' : erro}" /></p><a class="btn" href="${fn:escapeXml(homeUrl)}">Voltar ao início</a></section>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
