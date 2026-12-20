<c:set var="creation" value="${empty form.id}"/>
<c:set var="titre" value="${creation ? 'Nouvelle classe' : 'Modifier une classe'}"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<nav aria-label="fil d'Ariane" class="mb-2"><a href="${ctx}/admin/classes">← Classes</a></nav>
<h1 class="h3 mb-3"><c:out value="${titre}"/></h1>

<div class="card">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/classes/enregistrer">
            <e:csrf/>
            <c:if test="${not creation}"><input type="hidden" name="id" value="<c:out value='${form.id}'/>"></c:if>
            <div class="row g-3">
                <div class="col-md-4">
                    <label for="nom" class="form-label">Nom *</label>
                    <input id="nom" name="nom" class="form-control" maxlength="30" required placeholder="4IIR-G3"
                           value="<c:out value='${form.nom}'/>">
                </div>
                <div class="col-md-4">
                    <label for="niveau" class="form-label">Niveau</label>
                    <input id="niveau" name="niveau" class="form-control" maxlength="30" placeholder="4ème année"
                           value="<c:out value='${form.niveau}'/>">
                </div>
                <div class="col-md-4">
                    <label for="filiere" class="form-label">Filière</label>
                    <input id="filiere" name="filiere" class="form-control" maxlength="60"
                           value="<c:out value='${form.filiere}'/>">
                </div>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-link" href="${ctx}/admin/classes">Annuler</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
