<%@ tag body-content="empty" pageEncoding="UTF-8" description="Champ caché portant le jeton anti-CSRF, à placer dans chaque formulaire POST" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<input type="hidden" name="_csrf" value="<c:out value='${requestScope.csrfJeton}'/>">
