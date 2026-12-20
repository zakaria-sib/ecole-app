<%-- Erreurs non couvertes par une page dédiée (400, 405…) : le code vient du conteneur (nombre, pas de texte libre) --%>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:set var="titre" value="Requête impossible"/>
<c:set var="explication" value="La requête n'a pas pu être traitée."/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>
<%@ include file="/WEB-INF/jspf/erreur.jspf" %>
<%@ include file="/WEB-INF/jspf/pied.jspf" %>
