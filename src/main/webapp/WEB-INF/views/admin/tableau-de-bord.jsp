<c:set var="titre" value="Tableau de bord"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<h1 class="h3 mb-4">Tableau de bord</h1>

<div class="row g-3 mb-4">
    <div class="col-6 col-md-3">
        <a class="card text-decoration-none h-100" href="${ctx}/admin/etudiants">
            <div class="card-body">
                <div class="text-muted small">Étudiants</div>
                <div class="display-6">${tb.nbEtudiants}</div>
                <div class="small text-muted">dont ${tb.nbEtudiantsActifs} actifs</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a class="card text-decoration-none h-100" href="${ctx}/admin/enseignants">
            <div class="card-body">
                <div class="text-muted small">Enseignants</div>
                <div class="display-6">${tb.nbEnseignants}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a class="card text-decoration-none h-100" href="${ctx}/admin/classes">
            <div class="card-body">
                <div class="text-muted small">Classes</div>
                <div class="display-6">${tb.nbClasses}</div>
            </div>
        </a>
    </div>
    <div class="col-6 col-md-3">
        <a class="card text-decoration-none h-100" href="${ctx}/admin/matieres">
            <div class="card-body">
                <div class="text-muted small">Matières</div>
                <div class="display-6">${tb.nbMatieres}</div>
            </div>
        </a>
    </div>
</div>

<div class="card">
    <div class="card-header fw-semibold">Moyenne générale par classe</div>
    <div class="table-responsive">
        <table class="table table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr><th>Classe</th><th class="text-end">Étudiants</th><th class="text-end">Moyenne /20</th></tr>
            </thead>
            <tbody>
            <c:forEach var="ligne" items="${tb.classes}">
                <tr>
                    <td><c:out value="${ligne.nom}"/></td>
                    <td class="text-end">${ligne.nbEtudiants}</td>
                    <td class="text-end">
                        <c:choose>
                            <c:when test="${empty ligne.moyenne}"><span class="text-muted">—</span></c:when>
                            <c:otherwise><fmt:formatNumber value="${ligne.moyenne}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                        </c:choose>
                    </td>
                </tr>
            </c:forEach>
            <c:if test="${empty tb.classes}">
                <tr><td colspan="3" class="text-muted text-center">Aucune classe.</td></tr>
            </c:if>
            </tbody>
        </table>
    </div>
    <div class="card-footer small text-muted">
        Moyenne de la classe = moyenne des moyennes générales de ses étudiants (pondérées par les coefficients).
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
