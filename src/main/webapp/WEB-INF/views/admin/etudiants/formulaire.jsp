<c:set var="creation" value="${empty form.id}"/>
<c:set var="titre" value="${creation ? 'Nouvel étudiant' : 'Modifier un étudiant'}"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<nav aria-label="fil d'Ariane" class="mb-2">
    <a href="${ctx}/admin/etudiants">← Étudiants</a>
</nav>
<h1 class="h3 mb-3"><c:out value="${titre}"/></h1>

<div class="card mb-4">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/etudiants/enregistrer">
            <e:csrf/>
            <c:if test="${not creation}"><input type="hidden" name="id" value="<c:out value='${form.id}'/>"></c:if>
            <div class="row g-3">
                <div class="col-md-6">
                    <label for="nom" class="form-label">Nom *</label>
                    <input id="nom" name="nom" class="form-control" maxlength="60" required value="<c:out value='${form.nom}'/>">
                </div>
                <div class="col-md-6">
                    <label for="prenom" class="form-label">Prénom *</label>
                    <input id="prenom" name="prenom" class="form-control" maxlength="60" required value="<c:out value='${form.prenom}'/>">
                </div>
                <div class="col-md-6">
                    <label for="email" class="form-label">Email *</label>
                    <input id="email" name="email" type="email" class="form-control" maxlength="120" required value="<c:out value='${form.email}'/>">
                </div>
                <div class="col-md-6">
                    <label for="matricule" class="form-label">Matricule *</label>
                    <input id="matricule" name="matricule" class="form-control" maxlength="20" required value="<c:out value='${form.matricule}'/>">
                </div>
                <div class="col-md-6">
                    <label for="dateNaissance" class="form-label">Date de naissance</label>
                    <input id="dateNaissance" name="dateNaissance" type="date" class="form-control" value="<c:out value='${form.dateNaissance}'/>">
                </div>
                <div class="col-md-6">
                    <label for="classeId" class="form-label">Classe</label>
                    <select id="classeId" name="classeId" class="form-select">
                        <option value="">— Aucune —</option>
                        <c:forEach var="c" items="${classes}">
                            <option value="${c.id}" ${form.classeId == c.id ? 'selected' : ''}><c:out value="${c.nom}"/></option>
                        </c:forEach>
                    </select>
                </div>
                <c:if test="${creation}">
                    <div class="col-md-6">
                        <label for="motDePasse" class="form-label">Mot de passe initial *</label>
                        <input id="motDePasse" name="motDePasse" type="password" class="form-control"
                               autocomplete="new-password" required minlength="8">
                        <div class="form-text">8 caractères minimum, dont une lettre et un chiffre. À communiquer à l'étudiant.</div>
                    </div>
                </c:if>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-link" href="${ctx}/admin/etudiants">Annuler</a>
            </div>
        </form>
    </div>
</div>

<c:if test="${not creation}">
    <div class="card">
        <div class="card-header fw-semibold">Réinitialiser le mot de passe</div>
        <div class="card-body">
            <form method="post" action="${ctx}/admin/etudiants/mot-de-passe" class="row g-2 align-items-end">
                <e:csrf/>
                <input type="hidden" name="id" value="<c:out value='${form.id}'/>">
                <div class="col-md-6">
                    <label for="nouveauMotDePasse" class="form-label">Nouveau mot de passe</label>
                    <input id="nouveauMotDePasse" name="nouveauMotDePasse" type="password" class="form-control"
                           autocomplete="new-password" required minlength="8">
                </div>
                <div class="col-md-6">
                    <button type="submit" class="btn btn-outline-secondary">Réinitialiser</button>
                </div>
            </form>
        </div>
    </div>
</c:if>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
