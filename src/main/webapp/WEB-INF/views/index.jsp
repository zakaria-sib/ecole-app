<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>Gestion d'École</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css" rel="stylesheet">
</head>
<body class="bg-light">
<div class="container py-5">
    <div class="card shadow-sm">
        <div class="card-body">
            <%-- c:out échappe le HTML : protection XSS --%>
            <h1 class="h3 mb-3"><c:out value="${message}"/></h1>
            <p class="text-muted mb-4">
                Page générée le <c:out value="${dateHeure}"/>
                — Java <c:out value="${javaVersion}"/>
                — <c:out value="${serveur}"/>
            </p>

            <h2 class="h5">Pile technique</h2>
            <ul class="list-group mb-3">
                <c:forEach var="m" items="${modules}" varStatus="st">
                    <li class="list-group-item">
                        <span class="badge text-bg-primary me-2">${st.count}</span>
                        <c:out value="${m}"/>
                    </li>
                </c:forEach>
            </ul>

            <c:choose>
                <c:when test="${not empty modules}">
                    <div class="alert alert-success mb-0">JSTL fonctionne : <c:out value="${modules.size()}"/> modules listés.</div>
                </c:when>
                <c:otherwise>
                    <div class="alert alert-warning mb-0">Aucun module.</div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>
</div>
</body>
</html>
