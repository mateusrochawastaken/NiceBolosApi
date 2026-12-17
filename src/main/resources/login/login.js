let APIURL = /*[[${APIHOST}]]*/ "http://localhost:80"
let senha = prompt("Editor de cardapio\nInsira a senha:")
window.location.replace(APIURL + "/editor?senha=" + senha)