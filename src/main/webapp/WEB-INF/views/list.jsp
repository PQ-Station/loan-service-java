<%@ page contentType="text/html;charset=UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html>
<head><meta charset="UTF-8"><title>Loans</title></head>
<body>
  <h1>Loans</h1>
  <p><a href="<c:url value='/loans/apply'/>">Apply for a loan</a></p>
  <table border="1" cellpadding="4">
    <tr><th>ID</th><th>Applicant</th><th>Amount</th><th>Term (months)</th><th>Status</th></tr>
    <c:forEach var="loan" items="${loans}">
      <tr>
        <td><a href="<c:url value='/loans/view'><c:param name='id' value='${loan.id}'/></c:url>">${loan.id}</a></td>
        <td><c:out value="${loan.applicant}"/></td>
        <td>${loan.amount}</td>
        <td>${loan.termMonths}</td>
        <td>${loan.status}</td>
      </tr>
    </c:forEach>
  </table>
</body>
</html>
