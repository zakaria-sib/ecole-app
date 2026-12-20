<c:set var="titre" value="Étudiants"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-3">
    <h1 class="h3 mb-0">Étudiants <span class="badge text-bg-secondary">${fn:length(etudiants)}</span></h1>
    <div class="d-flex gap-2">
        <%-- Filtre par classe : formulaire GET (lecture seule, pas de jeton CSRF nécessaire) --%>
        <form method="get" action="${ctx}/admin/etudiants" class="d-flex gap-2">
            <select name="classeId" class="form-select form-select-sm" aria-label="Filtrer par classe">
                <option value="">Toutes les classes</option>
                <c:forEach var="c" items="${classes}">
                    <option value="${c.id}" ${c.id == classeId ? 'selected' : ''}><c:out value="${c.nom}"/></option>
                </c:forEach>
            </select>
            <button type="submit" class="btn btn-sm btn-outline-secondary">Filtrer</button>
        </form>
        <a class="btn btn-sm btn-primary" href="${ctx}/admin/etudiants/nouveau">+ Nouvel étudiant</a>
    </div>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Matricule</th><th>Nom</th><th>Email</th><th>Classe</th><th>Statut</th><th class="text-end">Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="et" items="${etudiants}">
                <tr class="${et.actif ? '' : 'text-muted'}">
                    <td><c:out value="${et.matricule}"/></td>
                    <td><c:out value="${et.nom}"/> <c:out value="${et.prenom}"/></td>
                    <td><c:out value="${et.email}"/></td>
                    <td><c:out value="${empty et.classe ? '—' : et.classe.nom}"/></td>
                    <td>
                        <span class="badge ${et.actif ? 'text-bg-success' : 'text-bg-secondary'}">${et.actif ? 'Actif' : 'Désactivé'}</span>
                    </td>
                    <td class="text-end text-nowrap">
                        <a class="btn btn-sm btn-outline-primary" href="${ctx}/admin/etudiants/modifier?id=${et.id}">Modifier</a>
                        <form method="post" class="d-inline"
                              action="${ctx}/admin/etudiants/${et.actif ? 'desactiver' : 'reactiver'}">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${et.id}">
                            <button type="submit" class="btn btn-sm ${et.actif ? 'btn-outline-warning' : 'btn-outline-success'}">
                                    ${et.actif ? 'Désactiver' : 'Réactiver'}
                            </button>
                        </form>
                        <form method="post" class="d-inline" action="${ctx}/admin/etudiants/supprimer"
                              data-confirmation="Supprimer définitivement cet étudiant ? (Seulement possible s'il n'a ni note ni absence.)">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${et.id}">
                            <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty etudiants}">
                <tr><td colspan="6" class="text-center text-muted">Aucun étudiant.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
