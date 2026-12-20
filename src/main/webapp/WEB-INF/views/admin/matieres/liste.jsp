<c:set var="titre" value="Matières"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h1 class="h3 mb-0">Matières <span class="badge text-bg-secondary">${fn:length(matieres)}</span></h1>
    <a class="btn btn-sm btn-primary" href="${ctx}/admin/matieres/nouveau">+ Nouvelle matière</a>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Code</th><th>Nom</th><th class="text-end">Coefficient</th><th>Enseignants</th><th class="text-end">Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="m" items="${matieres}">
                <tr>
                    <td class="fw-semibold"><c:out value="${m.code}"/></td>
                    <td><c:out value="${m.nom}"/></td>
                    <td class="text-end"><fmt:formatNumber value="${m.coefficient}" maxFractionDigits="2"/></td>
                    <td>
                        <c:forEach var="ens" items="${m.enseignants}" varStatus="s">
                            <c:out value="${ens.prenom} ${ens.nom}"/>${s.last ? '' : ', '}
                        </c:forEach>
                        <c:if test="${empty m.enseignants}"><span class="text-muted small">aucun</span></c:if>
                    </td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="${ctx}/admin/matieres/modifier?id=${m.id}">Modifier</a>
                        <form method="post" class="d-inline" action="${ctx}/admin/matieres/supprimer"
                              data-confirmation="Supprimer cette matière ? (Seulement possible si elle n'est utilisée nulle part.)">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${m.id}">
                            <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty matieres}">
                <tr><td colspan="5" class="text-center text-muted">Aucune matière.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
