<c:set var="titre" value="Connexion"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="carte-connexion mx-auto">
    <div class="card shadow-sm">
        <div class="card-body p-4">
            <h1 class="h4 mb-4 text-center">Connexion</h1>

            <c:if test="${not empty info}">
                <div class="alert alert-info" role="status"><c:out value="${info}"/></div>
            </c:if>
            <c:if test="${not empty erreur}">
                <div class="alert alert-danger" role="alert"><c:out value="${erreur}"/></div>
            </c:if>

            <form method="post" action="${ctx}/login" novalidate>
                <e:csrf/>
                <div class="mb-3">
                    <label for="email" class="form-label">Adresse email</label>
                    <input type="email" class="form-control" id="email" name="email" maxlength="120"
                           autocomplete="username" required autofocus value="<c:out value='${email}'/>">
                </div>
                <div class="mb-4">
                    <label for="motDePasse" class="form-label">Mot de passe</label>
                    <input type="password" class="form-control" id="motDePasse" name="motDePasse"
                           autocomplete="current-password" required>
                </div>
                <button type="submit" class="btn btn-primary w-100">Se connecter</button>
            </form>
        </div>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
