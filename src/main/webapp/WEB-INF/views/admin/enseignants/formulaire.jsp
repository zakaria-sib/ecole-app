<c:set var="creation" value="${empty form.id}"/>
<c:set var="titre" value="${creation ? 'Nouvel enseignant' : 'Modifier un enseignant'}"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<nav aria-label="fil d'Ariane" class="mb-2"><a href="${ctx}/admin/enseignants">← Enseignants</a></nav>
<h1 class="h3 mb-3"><c:out value="${titre}"/></h1>

<div class="card mb-4">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/enseignants/enregistrer">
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
                    <label for="specialite" class="form-label">Spécialité</label>
                    <input id="specialite" name="specialite" class="form-control" maxlength="100" value="<c:out value='${form.specialite}'/>">
                </div>
                <c:if test="${creation}">
                    <div class="col-md-6">
                        <label for="motDePasse" class="form-label">Mot de passe initial *</label>
                        <input id="motDePasse" name="motDePasse" type="password" class="form-control"
                               autocomplete="new-password" required minlength="8">
                        <div class="form-text">8 caractères minimum, dont une lettre et un chiffre.</div>
                    </div>
                </c:if>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-link" href="${ctx}/admin/enseignants">Annuler</a>
            </div>
        </form>
    </div>
</div>

<c:if test="${not creation}">
    <div class="card">
        <div class="card-header fw-semibold">Réinitialiser le mot de passe</div>
        <div class="card-body">
            <form method="post" action="${ctx}/admin/enseignants/mot-de-passe" class="row g-2 align-items-end">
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
