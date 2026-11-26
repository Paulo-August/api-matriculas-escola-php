<%@ include file="/WEB-INF/views/fragments/directives.jspf" %>
<!DOCTYPE html>
<html lang="pt-BR">
<head>
<%@ include file="/WEB-INF/views/fragments/head.jspf" %>
<title>Sistema de Matrículas | Escola</title>
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/nav.jspf" %>
<main id="conteudo">
<section class="hero">
  <span class="eyebrow">Gestão escolar</span>
  <h1>Organize os próximos passos<br>de cada aluno.</h1>
  <p>Cadastre estudantes, organize cursos e acompanhe as matrículas em um só lugar.</p>
  <a class="btn" href="${fn:escapeXml(matriculasUrl)}?acao=novo">Nova matrícula <span aria-hidden="true">&rarr;</span></a>
</section>
<section class="cards" aria-label="Áreas do sistema">
  <a class="card" href="${fn:escapeXml(alunosUrl)}"><span class="card-number">01</span><h2>Alunos</h2><p>Mantenha os dados dos estudantes organizados e atualizados.</p><span class="card-link">Gerenciar alunos &rarr;</span></a>
  <a class="card" href="${fn:escapeXml(cursosUrl)}"><span class="card-number">02</span><h2>Cursos</h2><p>Defina a carga horária, a disponibilidade e o total de vagas.</p><span class="card-link">Gerenciar cursos &rarr;</span></a>
  <a class="card" href="${fn:escapeXml(matriculasUrl)}"><span class="card-number">03</span><h2>Matrículas</h2><p>Vincule alunos aos cursos e acompanhe o status de cada matrícula.</p><span class="card-link">Gerenciar matrículas &rarr;</span></a>
</section>
<div class="help-note"><strong>Comece por aqui:</strong> cadastre um aluno e um curso. Depois, crie a matrícula e acompanhe sua situação.</div>
</main>
<%@ include file="/WEB-INF/views/fragments/footer.jspf" %>
</body>
</html>
