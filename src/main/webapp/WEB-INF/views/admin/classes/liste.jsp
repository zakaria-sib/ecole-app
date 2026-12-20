<c:set var="titre" value="Classes"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h1 class="h3 mb-0">Classes <span class="badge text-bg-secondary">${fn:length(classes)}</span></h1>
    <a class="btn btn-sm btn-primary" href="${ctx}/admin/classes/nouveau">+ Nouvelle classe</a>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Nom</th><th>Niveau</th><th>Filière</th><th class="text-end">Étudiants</th><th>Programme</th><th class="text-end">Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="cl" items="${classes}">
                <tr>
                    <td class="fw-semibold"><c:out value="${cl.nom}"/></td>
                    <td><c:out value="${cl.niveau}"/></td>
                    <td><c:out value="${cl.filiere}"/></td>
                    <td class="text-end">
                        <a href="${ctx}/admin/etudiants?classeId=${cl.id}">${empty effectifs[cl.id] ? 0 : effectifs[cl.id]}</a>
                    </td>
                    <td>
                        <c:forEach var="m" items="${cl.matieres}">
                            <span class="badge text-bg-info"><c:out value="${m.code}"/></span>
                        </c:forEach>
                        <c:if test="${empty cl.matieres}"><span class="text-muted small">aucune</span></c:if>
                    </td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="${ctx}/admin/classes/modifier?id=${cl.id}">Modifier</a>
                        <a class="btn btn-sm btn-outline-info" href="${ctx}/admin/classes/matieres?id=${cl.id}">Programme</a>
                        <form method="post" class="d-inline" action="${ctx}/admin/classes/supprimer"
                              data-confirmation="Supprimer cette classe ? (Seulement possible si elle ne contient aucun étudiant.)">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${cl.id}">
                            <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty classes}">
                <tr><td colspan="6" class="text-center text-muted">Aucune classe.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
