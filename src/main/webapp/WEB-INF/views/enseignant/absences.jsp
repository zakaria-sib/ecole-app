<c:set var="titre" value="Absences"/>
<c:set var="onglet" value="absences"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>
<%@ include file="/WEB-INF/jspf/onglets-enseignant.jspf" %>

<div class="card mb-4">
    <div class="card-header fw-semibold">Nouvelle absence</div>
    <div class="card-body">
        <form method="post" action="${ctx}/enseignant/absences" class="row g-3 align-items-end">
            <e:csrf/>
            <input type="hidden" name="classeId" value="${feuille.classeId}">
            <input type="hidden" name="matiereId" value="${feuille.matiereId}">
            <div class="col-md-4">
                <label for="etudiantId" class="form-label">Étudiant *</label>
                <select id="etudiantId" name="etudiantId" class="form-select" required>
                    <option value="">— choisir —</option>
                    <%-- Étudiants actifs seulement --%>
                    <c:forEach var="l" items="${feuille.lignesActives}">
                        <option value="${l.etudiantId}" ${form.etudiantId eq l.etudiantId.toString() ? 'selected' : ''}>
                            <c:out value="${l.nom} ${l.prenom}"/>
                        </option>
                    </c:forEach>
                </select>
            </div>
            <div class="col-md-2">
                <label for="date" class="form-label">Date *</label>
                <input id="date" name="date" type="date" class="form-control" required max="${aujourdhui}"
                       value="<c:out value='${empty form.date ? aujourdhui : form.date}'/>">
            </div>
            <div class="col-md-4">
                <label for="motif" class="form-label">Motif</label>
                <input id="motif" name="motif" class="form-control" maxlength="255" value="<c:out value='${form.motif}'/>">
            </div>
            <div class="col-md-2">
                <div class="form-check mb-2">
                    <input class="form-check-input" type="checkbox" id="justifiee" name="justifiee" value="on"
                    ${not empty form.justifiee ? 'checked' : ''}>
                    <label class="form-check-label" for="justifiee">Justifiée</label>
                </div>
                <button type="submit" class="btn btn-primary w-100">Enregistrer</button>
            </div>
        </form>
    </div>
</div>

<div class="card">
    <div class="card-header fw-semibold">Historique <span class="badge text-bg-secondary">${fn:length(absences)}</span></div>
    <div class="table-responsive">
        <table class="table table-sm table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Date</th><th>Étudiant</th><th>Motif</th><th>État</th><th class="text-end">Actions</th></tr>
            </thead>
            <tbody>
            <c:forEach var="a" items="${absences}">
                <tr>
                    <td class="text-nowrap"><e:date valeur="${a.date}"/></td>
                    <td>
                        <c:out value="${a.etudiant.nom} ${a.etudiant.prenom}"/>
                        <c:if test="${not a.etudiant.actif}"><span class="badge text-bg-secondary">désactivé</span></c:if>
                    </td>
                    <td><c:out value="${a.motif}"/></td>
                    <td>
                        <span class="badge ${a.justifiee ? 'text-bg-success' : 'text-bg-warning'}">${a.justifiee ? 'Justifiée' : 'Non justifiée'}</span>
                    </td>
                    <td class="text-end text-nowrap">
                        <form method="post" class="d-inline" action="${ctx}/enseignant/absences/justification">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${a.id}">
                            <input type="hidden" name="classeId" value="${feuille.classeId}">
                            <input type="hidden" name="matiereId" value="${feuille.matiereId}">
                            <input type="hidden" name="justifiee" value="${not a.justifiee}">
                            <button type="submit" class="btn btn-sm btn-outline-secondary">${a.justifiee ? 'Non justifiée' : 'Justifier'}</button>
                        </form>
                        <form method="post" class="d-inline" action="${ctx}/enseignant/absences/supprimer"
                              data-confirmation="Supprimer cette absence (erreur de saisie) ?">
                            <e:csrf/>
                            <input type="hidden" name="id" value="${a.id}">
                            <input type="hidden" name="classeId" value="${feuille.classeId}">
                            <input type="hidden" name="matiereId" value="${feuille.matiereId}">
                            <button type="submit" class="btn btn-sm btn-outline-danger">Supprimer</button>
                        </form>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty absences}">
                <tr><td colspan="5" class="text-center text-muted">Aucune absence dans cette matière.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
