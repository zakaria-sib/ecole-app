<c:set var="titre" value="Moyennes"/>
<c:set var="onglet" value="moyennes"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>
<%@ include file="/WEB-INF/jspf/onglets-enseignant.jspf" %>

<div class="row g-3 mb-3">
    <div class="col-6 col-md-3">
        <div class="card h-100"><div class="card-body">
            <div class="text-muted small">Moyenne de la classe en <c:out value="${feuille.matiereCode}"/></div>
            <div class="display-6">
                <c:choose>
                    <c:when test="${empty feuille.moyenneMatiere}">—</c:when>
                    <c:otherwise><fmt:formatNumber value="${feuille.moyenneMatiere}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                </c:choose>
            </div>
        </div></div>
    </div>
    <div class="col-6 col-md-3">
        <div class="card h-100"><div class="card-body">
            <div class="text-muted small">Moyenne générale de la classe</div>
            <div class="display-6">
                <c:choose>
                    <c:when test="${empty feuille.moyenneGenerale}">—</c:when>
                    <c:otherwise><fmt:formatNumber value="${feuille.moyenneGenerale}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                </c:choose>
            </div>
        </div></div>
    </div>
</div>

<div class="card">
    <div class="table-responsive">
        <table class="table table-sm table-hover mb-0 align-middle">
            <thead class="table-light">
            <tr>
                <th>Étudiant</th>
                <th class="text-end">Contrôle</th><th class="text-end">Examen</th>
                <th class="text-end">Moyenne <c:out value="${feuille.matiereCode}"/></th>
                <th class="text-end">Moyenne générale</th>
            </tr>
            </thead>
            <tbody>
            <%-- TOUS les étudiants, désactivés compris (historique) --%>
            <c:forEach var="l" items="${feuille.lignes}">
                <tr class="${l.actif ? '' : 'text-muted'}">
                    <td>
                        <c:out value="${l.nom} ${l.prenom}"/>
                        <c:if test="${not l.actif}"><span class="badge text-bg-secondary">désactivé</span></c:if>
                    </td>
                    <c:forEach var="v" items="${[l.controle, l.examen, l.moyenneMatiere, l.moyenneGenerale]}" varStatus="s">
                        <td class="text-end ${s.index == 2 ? 'fw-semibold' : ''}">
                            <c:choose>
                                <c:when test="${empty v}">—</c:when>
                                <c:otherwise><fmt:formatNumber value="${v}" minFractionDigits="2" maxFractionDigits="2"/></c:otherwise>
                            </c:choose>
                        </td>
                    </c:forEach>
                </tr>
            </c:forEach>
            </tbody>
        </table>
    </div>
    <div class="card-footer small text-muted">
        Moyenne matière = 0,6 × examen + 0,4 × contrôle (une seule note : cette note).
        Moyenne générale pondérée par les coefficients, toutes matières confondues.
        Les comptes désactivés restent comptés.
        <c:if test="${feuille.nbSansNote > 0}">${feuille.nbSansNote} étudiant(s) sans note dans cette matière (non comptés).</c:if>
    </div>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
