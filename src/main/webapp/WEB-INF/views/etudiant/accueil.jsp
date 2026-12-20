<c:set var="titre" value="Mon espace"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<h1 class="h3 mb-3">Espace étudiant</h1>
<p class="lead">Bienvenue, <c:out value="${moi.nomComplet}"/>.</p>
<div class="alert alert-secondary">Vos notes, moyennes et absences : bientôt disponibles.</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
