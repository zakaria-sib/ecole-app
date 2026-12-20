<c:set var="titre" value="Enseignants"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="d-flex justify-content-between align-items-center mb-3">
    <h1 class="h3 mb-0">Enseignants <span class="badge text-bg-secondary">${fn:length(enseignants)}</span></h1>
    <a class="btn btn-sm btn-primary" href="${ctx}/admin/enseignants/nouveau">+ Nouvel enseignant</a>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Nom</th><th>Email</th><th>Spécialité</th><th>Matières</th><th>Statut</th><th class="text-end">Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="ens" items="${enseignants}">
                <tr class="${ens.actif ? '' : 'text-muted'}">
                    <td><c:out value="${ens.nom}"/> <c:out value="${ens.prenom}"/></td>
                    <td><c:out value="${ens.email}"/></td>
                    <td><c:out value="${ens.specialite}"/></td>
                    <td>
                        <c:forEach var="m" items="${ens.matieres}">
                            <span class="badge text-bg-info"><c:out value="${m.code}"/></span>
                        </c:forEach>
                        <c:if test="${empty ens.matieres}"><span class="text-muted small">aucune</span></c:if>
                    </td>
                    <td>
                        <span class="badge ${ens.actif ? 'text-bg-success' : 'text-bg-secondary'}">${ens.actif ? 'Actif' : 'Désactivé'}</span>
                    </td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="${ctx}/admin/enseignants/modifier?id=${ens.id}">Modifier</a>
                        <a class="btn btn-sm btn-outline-info" href="${ctx}/admin/enseignants/matieres?id=${ens.id}">Matières</a>
                        <form method="post" class="d-inline"
                              action="${ctx}/admin/enseignants/${ens.actif ? 'desactiver' : 'reactiver'}">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${ens.id}">
                            <button type="submit" class="btn btn-sm ${ens.actif ? 'btn-outline-warning' : 'btn-outline-success'}">
                                    ${ens.actif ? 'Désactiver' : 'Réactiver'}
                            </button>
                        </form>
                        <form method="post" class="d-inline" action="${ctx}/admin/enseignants/supprimer"
                              data-confirmation="Supprimer définitivement cet enseignant ? (Seulement possible s'il n'a saisi aucune note.)">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${ens.id}">
                            <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty enseignants}">
                <tr><td colspan="6" class="text-center text-muted">Aucun enseignant.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
