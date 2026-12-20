<c:set var="titre" value="Matières enseignées"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<nav aria-label="fil d'Ariane" class="mb-2"><a href="${ctx}/admin/enseignants">← Enseignants</a></nav>
<h1 class="h3 mb-1">Matières enseignées</h1>
<p class="text-muted mb-3"><c:out value="${enseignant.prenom}"/> <c:out value="${enseignant.nom}"/></p>

<div class="card">
    <div class="card-body">
        <form method="post" action="${ctx}/admin/enseignants/matieres">
            <e:csrf/>
            <input type="hidden" name="id" value="${enseignant.id}">
            <c:forEach var="m" items="${matieres}">
                <div class="form-check">
                    <input class="form-check-input" type="checkbox" name="matiereIds" value="${m.id}"
                           id="m${m.id}" ${coches.contains(m.id) ? 'checked' : ''}>
                    <label class="form-check-label" for="m${m.id}">
                        <strong><c:out value="${m.code}"/></strong> — <c:out value="${m.nom}"/>
                    </label>
                </div>
            </c:forEach>
            <c:if test="${empty matieres}"><p class="text-muted">Aucune matière : créez-en d'abord.</p></c:if>
            <div class="mt-3">
                <button type="submit" class="btn btn-primary">Enregistrer</button>
                <a class="btn btn-link" href="${ctx}/admin/enseignants">Annuler</a>
            </div>
        </form>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
