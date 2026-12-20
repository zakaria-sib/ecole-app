<c:set var="creation" value="${empty form.id}"/>
<c:set var="titre" value="${creation ? 'Nouvelle matière' : 'Modifier une matière'}"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<nav aria-label="fil d'Ariane" class="mb-2"><a href="${ctx}/admin/matieres">← Matières</a></nav>
<h1 class="h3 mb-3"><c:out value="${titre}"/></h1>

<div class="card">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/matieres/enregistrer">
            <e:csrf/>
            <c:if test="${not creation}"><input type="hidden" name="id" value="<c:out value='${form.id}'/>"></c:if>
            <div class="row g-3">
                <div class="col-md-3">
                    <label for="code" class="form-label">Code *</label>
                    <input id="code" name="code" class="form-control text-uppercase" maxlength="20" required
                           placeholder="JAVA" value="<c:out value='${form.code}'/>">
                </div>
                <div class="col-md-6">
                    <label for="nom" class="form-label">Nom *</label>
                    <input id="nom" name="nom" class="form-control" maxlength="100" required value="<c:out value='${form.nom}'/>">
                </div>
                <div class="col-md-3">
                    <label for="coefficient" class="form-label">Coefficient *</label>
                    <input id="coefficient" name="coefficient" class="form-control" inputmode="decimal" required
                           placeholder="2 ou 1,5" value="<c:out value='${form.coefficient}'/>">
                </div>
            </div>
            <div class="mt-4">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-link" href="${ctx}/admin/matieres">Annuler</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
