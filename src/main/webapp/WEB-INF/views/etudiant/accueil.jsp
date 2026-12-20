<c:set var="titre" value="Mon espace"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-3">
    <div>
        <h1 class="h3 mb-1"><c:out value="${bulletin.prenom} ${bulletin.nom}"/></h1>
        <p class="text-muted mb-0">
            Matricule <c:out value="${bulletin.matricule}"/> ·
            <c:choose>
                <c:when test="${empty bulletin.classe}">aucune classe</c:when>
                <c:otherwise>classe <c:out value="${bulletin.classe}"/></c:otherwise>
            </c:choose>
        </p>
    </div>
    <%-- Lien GET sans identifiant : le serveur exporte toujours le bulletin de l'étudiant connecté --%>
    <a class="btn btn-outline-primary" href="${ctx}/etudiant/bulletin.csv">Exporter mon bulletin (CSV)</a>
</div>

<div class="row g-3 mb-4">
    <div class="col-6 col-md-3">
        <div class="card h-100"><div class="card-body">
            <div class="text-muted small">Moyenne générale</div>
            <div class="display-6">
                <c:choose>
                    <c:when test="${empty bulletin.moyenneGenerale}">—</c:when>
                    <c:otherwise><fmt:formatNumber value="${bulletin.moyenneGenerale}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                </c:choose>
            </div>
            <div class="small text-muted">sur 20, pondérée par les coefficients</div>
        </div></div>
    </div>
    <div class="col-6 col-md-3">
        <div class="card h-100"><div class="card-body">
            <div class="text-muted small">Absences</div>
            <div class="display-6">${fn:length(bulletin.absences)}</div>
            <div class="small text-muted">dont ${bulletin.nbAbsencesNonJustifiees} non justifiée(s)</div>
        </div></div>
    </div>
</div>

<div class="card mb-4">
    <div class="card-header fw-semibold">Notes et moyennes par matière</div>
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Matière</th><th class="text-end">Coef.</th><th class="text-end">Contrôle</th>
                <th class="text-end">Examen</th><th class="text-end">Moyenne</th></tr>
            </thead>
            <tbody>
            <c:forEach var="l" items="${bulletin.lignes}">
                <tr>
                    <td><span class="badge text-bg-info"><c:out value="${l.code}"/></span> <c:out value="${l.nom}"/></td>
                    <td class="text-end"><fmt:formatNumber value="${l.coefficient}" maxFractionDigits="2"/></td>
                    <c:forEach var="v" items="${[l.controle, l.examen, l.moyenne]}" varStatus="s">
                        <td class="text-end ${s.last ? 'fw-semibold' : ''}">
                            <c:choose>
                                <c:when test="${empty v}"><span class="text-muted">—</span></c:when>
                                <c:otherwise><fmt:formatNumber value="${v}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                            </c:choose>
                        </td>
                    </c:forEach>
                </tr>
            </c:forEach>
            <c:if test="${empty bulletin.lignes}">
                <tr><td colspan="5" class="text-center text-muted">Aucune matière.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
    <div class="card-footer small text-muted">
        Moyenne d'une matière = 0,6 × examen + 0,4 × contrôle (une seule note : cette note).
    </div>
</div>

<div class="card">
    <div class="card-header fw-semibold">Mes absences</div>
    <div class="table-responsive">
        <table class="table table-sm table-hover mb-0 align-middle">
            <thead class="table-light"><tr><th>Date</th><th>Matière</th><th>État</th><th>Motif</th></tr></thead>
            <tbody>
            <c:forEach var="a" items="${bulletin.absences}">
                <tr>
                    <td class="text-nowrap"><e:date valeur="${a.date}"/></td>
                    <td><c:out value="${a.matiere.code}"/></td>
                    <td><span class="badge ${a.justifiee ? 'text-bg-success' : 'text-bg-warning'}">${a.justifiee ? 'Justifiée' : 'Non justifiée'}</span></td>
                    <td><c:out value="${a.motif}"/></td>
                </tr>
            </c:forEach>
            <c:if test="${empty bulletin.absences}">
                <tr><td colspan="4" class="text-center text-muted">Aucune absence.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
