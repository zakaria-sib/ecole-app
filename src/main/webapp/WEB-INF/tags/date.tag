<%@ tag body-content="empty" pageEncoding="UTF-8" trimDirectiveWhitespaces="true" description="Affiche une LocalDate au format français jj/mm/aaaa (fmt:formatDate ne connaît que java.util.Date)" %>
<%@ attribute name="valeur" required="true" type="java.time.LocalDate" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:if test="${not empty valeur}">${valeur.dayOfMonth lt 10 ? '0' : ''}${valeur.dayOfMonth}/${valeur.monthValue lt 10 ? '0' : ''}${valeur.monthValue}/${valeur.year}</c:if>
