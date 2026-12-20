<c:set var="titre" value="Saisie des notes"/>
<c:set var="onglet" value="notes"/>
<%@ include file="/WEB-INF/jspf/entete.jspf" %>
<%@ include file="/WEB-INF/jspf/onglets-enseignant.jspf" %>

<%-- Choix du type de note : simple lien GET, la page se recharge avec les valeurs de ce type --%>
<div class="btn-group mb-3" role="group" aria-label="Type de note">
    <c:forEach var="t" items="${types}">
        <a class="btn btn-sm ${t eq type ? 'btn-primary' : 'btn-outline-primary'}"
           href="${ctx}/enseignant/notes?${cible}&type=${t}">${t eq 'EXAMEN' ? 'Examen (60 %)' : 'Contrôle (40 %)'}</a>
    </c:forEach>
</div>

<div class="card">
    <form method="post" action="${ctx}/enseignant/notes">
        <e:csrf/>
        <input type="hidden" name="classeId" value="${feuille.classeId}">
        <input type="hidden" name="matiereId" value="${feuille.matiereId}">
        <input type="hidden" name="type" value="${type}">
        <div class="table-responsive">
            <table class="table table-sm table-hover mb-0 align-middle">
                <thead class="table-light">
                <tr>
                    <th>Matricule</th><th>Étudiant</th>
                    <th class="text-end">${type eq 'EXAMEN' ? 'Contrôle' : 'Examen'} (lecture)</th>
                    <th style="width: 9rem">${type eq 'EXAMEN' ? 'Examen' : 'Contrôle'} /20</th>
                </tr>
                </thead>
                <tbody>
                <%-- Étudiants ACTIFS seulement : un compte désactivé n'apparaît pas dans la saisie --%>
                <c:forEach var="l" items="${feuille.lignesActives}">
                    <c:set var="actuelle" value="${type eq 'EXAMEN' ? l.examen : l.controle}"/>
                    <c:set var="autre" value="${type eq 'EXAMEN' ? l.controle : l.examen}"/>
                    <tr>
                        <td class="text-muted small"><c:out value="${l.matricule}"/></td>
                        <td><label for="n${l.etudiantId}"><c:out value="${l.nom}"/> <c:out value="${l.prenom}"/></label></td>
                        <td class="text-end text-muted">
                            <c:choose>
                                <c:when test="${empty autre}">—</c:when>
                                <c:otherwise><fmt:formatNumber value="${autre}" maxFractionDigits="2"/></c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <%-- Après une erreur : ce qui a été tapé ; sinon : la note déjà enregistrée --%>
                            <c:choose>
                                <c:when test="${not empty saisies}"><c:set var="valeur" value="${saisies[l.etudiantId]}"/></c:when>
                                <c:when test="${not empty actuelle}"><fmt:formatNumber var="valeur" value="${actuelle}" maxFractionDigits="2" groupingUsed="false"/></c:when>
                                <c:otherwise><c:set var="valeur" value=""/></c:otherwise>
                            </c:choose>
                            <input id="n${l.etudiantId}" name="note_${l.etudiantId}" class="form-control form-control-sm"
                                   inputmode="decimal" autocomplete="off" value="<c:out value='${valeur}'/>">
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty feuille.lignesActives}">
                    <tr><td colspan="4" class="text-center text-muted">Aucun étudiant actif dans cette classe.</td></tr>
                </c:if>
                </tbody>
            </table>
        </div>
        <div class="card-footer d-flex justify-content-between align-items-center">
            <span class="small text-muted">Notes entre 0 et 20 (virgule acceptée). Case vide = note inchangée.
                Une seule valeur invalide et rien n'est enregistré.</span>
            <button type="submit" class="btn btn-primary" ${empty feuille.lignesActives ? 'disabled' : ''}>Enregistrer</button>
        </div>
    </form>
</div>

<%@ include file="/WEB-INF/jspf/pied.jspf" %>
