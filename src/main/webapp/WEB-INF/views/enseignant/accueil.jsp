<c:set var="titre" value="Mes classes"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>

<h1 class="h3 mb-1">Mes classes</h1>
<p class="text-muted mb-3">Bienvenue, <c:out value="${moi.nomComplet}"/>. Choisissez une classe et une matière.</p>

<c:choose>
    <c:when test="${empty affectations}">
        <div class="alert alert-secondary">
            Aucune classe ne vous est attribuée pour l'instant : l'administration doit vous affecter une matière
            qui figure au programme d'une classe.
        </div>
    </c:when>
    <c:otherwise>
        <div class="row g-3">
            <c:forEach var="a" items="${affectations}">
                <c:set var="cible" value="classeId=${a.classeId}&matiereId=${a.matiereId}"/>
                <div class="col-md-6 col-lg-4">
                    <div class="card h-100">
                        <div class="card-body">
                            <h2 class="h5 card-title mb-1"><c:out value="${a.classeNom}"/></h2>
                            <p class="mb-1">
                                <span class="badge text-bg-info"><c:out value="${a.matiereCode}"/></span>
                                <c:out value="${a.matiereNom}"/>
                            </p>
                            <p class="small text-muted mb-0">${a.nbEtudiantsActifs} étudiant(s) actif(s)</p>
                        </div>
                        <div class="card-footer bg-transparent d-flex gap-2">
                            <a class="btn btn-sm btn-primary" href="${ctx}/enseignant/notes?${cible}">Notes</a>
                            <a class="btn btn-sm btn-outline-primary" href="${ctx}/enseignant/absences?${cible}">Absences</a>
                            <a class="btn btn-sm btn-outline-secondary" href="${ctx}/enseignant/moyennes?${cible}">Moyennes</a>
                        </div>
                    </div>
                </div>
            </c:forEach>
        </div>
    </c:otherwise>
</c:choose>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
