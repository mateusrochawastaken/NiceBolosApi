const APIURL = /*[[${APIHOST}]]*/ "http://localhost:80"
let tipo = "Salgados"
let comanda ={}
let json

async function obterCardapio(){
    let response = await fetch(APIURL + "/obter-cardapio")
    json = await response.json()
    console.log("Cardapio obtido na API.")
    console.log(json);
}
function renderizaTipo(){
    for(let v of Object.keys(json.Cardapio[tipo])){
        let produto = document.createElement("div")
        produto.setAttribute("class", "produto")
        let thumb = document.createElement("img")
        thumb.setAttribute("src",APIURL + "/thumbs/" + json.Cardapio[tipo][v]["thumb"])
        let h1 = document.createElement("h1")
        h1.textContent = v
        let h2 = document.createElement("h2")
        h2.textContent = "Preço:" + json.Cardapio[tipo][v]["preco"] + "R$"
        let qtdade = document.createElement("div")
        qtdade.setAttribute("class","qtdade")
        let menos = document.createElement("input")
        let mais = document.createElement("input")
        menos.setAttribute("type","button")
        mais.setAttribute("type","button")
        menos.setAttribute("value","-")
        mais.setAttribute("value","+")
        menos.addEventListener("click",removeUnidadePedido)
        mais.addEventListener("click",addUnidadePedido)
        let text = document.createElement("input")
        text.setAttribute("type","text")
        text.setAttribute("value", "0");
        text.addEventListener("input",quantidadeAlterada)
        qtdade.append(menos,text,mais)
        produto.append(thumb)
        produto.appendChild(h1)
        produto.appendChild(h2)
        produto.appendChild(qtdade)
        document.getElementById(tipo.toLowerCase()).appendChild(produto)
    }
    console.log("Produtos renderizados")
}
function tipoClick(element){
    if(element.currentTarget.value == tipo) return
    document.getElementById(tipo.toLowerCase()).setAttribute("class","produtosNone")
    console.log(element.currentTarget)
    tipo = element.currentTarget.getAttribute("value")
    document.getElementById(tipo.toLowerCase()).setAttribute("class","produtos")
    if(!document.getElementById(tipo.toLowerCase()).hasChildNodes()) {
        renderizaTipo()
    }
}
async function enviar(){
    let formData = new FormData(document.getElementById("confirmaForm"))
    console.log(JSON.stringify(comanda))
    let response = await fetch(APIURL + "/enviar-comanda",{
        "body":JSON.stringify(comanda),
        "credentials":"include",// o telefone e a chave sao cookies
        "method":"POST"
    })
    console.log("Status code:"+response.status)
    let texto = await response.text()
    console.log("Response text:"+ texto)
    if(response.status==201){
        document.getElementById("feedback").getElementsByTagName("h1")[0].textContent ="Sucesso!"
        document.getElementById("feedback").getElementsByTagName("h2")[0].textContent =
            "Pedido enviado no seu WhatsApp, continue por la!"
    } else if(response.status == 400){
        let textJson = JSON.parse(texto)
        document.getElementById("feedback").getElementsByTagName("h1")[0].textContent =
            "Erro!Código: " + textJson.codigoErro
        document.getElementById("feedback").getElementsByTagName("h2")[0].textContent =
            textJson.mensagem
    } else if(response.status == 500){
        document.getElementById("feedback").getElementsByTagName("h1")[0].textContent = "Erro";
        document.getElementById("feedback").getElementsByTagName("h2")[0].textContent =
            "Problema interno na API(Http 500)"
    }
    document.getElementById("feedback").style.display = "block"
    document.getElementById("fog").style.display = "flex"
    return response
}
async function codigoCooldown(){
    const sleep = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
    let cooldownDiv = document.getElementById("cooldown")
    let segundosSpan = cooldownDiv.getElementsByTagName("span")[0]
    segundosSpan.textContent = "60"
    cooldownDiv.getElementsByTagName("input")[0].toggleAttribute("disabled",true)
    while(segundosSpan.textContent != "0"){
        console.log(segundosSpan.textContent)
        await sleep(1000);
        segundosSpan.textContent = String(Number(segundosSpan.textContent) - 1)
    }
    cooldownDiv.getElementsByTagName("input")[0].removeAttribute("disabled")
}
async function enviarCodigo(event){
    event.preventDefault()
    let formData = new FormData(document.getElementById("confirmaForm"))
    console.log(JSON.stringify(comanda))
    let headers = new Headers()
    headers.append("chave","123")
    let response = await fetch(APIURL + "/enviar-codigo?telefone=" + formData.get("telefone"),{
        "body":JSON.stringify(comanda),
        "headers":headers,
        "method":"POST"
    })
    console.log("Status code:"+response.status)
    let texto = await response.text()
    if(response.status == 201){
        document.getElementById("numero").style.display = "none"
        document.getElementById("codigo").style.display = "grid"
        codigoCooldown()
    }else if(response.status == 400){
        let textJson = JSON.parse(texto)
        document.getElementById("feedback").style.display = "block"
        document.getElementById("feedback").getElementsByTagName("h1")[0].textContent =
            "Erro!Código: " + textJson.codigoErro
        document.getElementById("feedback").getElementsByTagName("h2")[0].textContent =
            textJson.mensagem
    }else if(response.status == 500){
        document.getElementById("feedback").style.display = "block"
        document.getElementById("feedback").getElementsByTagName("h1")[0].textContent = "Erro";
        document.getElementById("feedback").getElementsByTagName("h2")[0].textContent =
            "Problema interno na API(Http 500)"
    }
}

async function verificarCodigo(event){
    event.preventDefault()
    let telData = new FormData(document.getElementById("confirmaForm"))
    let formData = new FormData(document.getElementById("codigo"))
    console.log(formData.get("otp"))
    let response = await fetch(APIURL + "/verificar-codigo?telefone=" +
        telData.get("telefone") + "&codigo=" + formData.get("otp"))
    console.log("Status code:"+response.status)
    let texto = await response.text()
    let chave = JSON.parse(texto).chave
    console.log(chave)
    if(chave != null){
        document.getElementById("codigo").style.display = "none"
        document.cookie = "chave=" + chave
        document.cookie = "telefone=" + telData.get("telefone")
        console.log(document.cookie)
        enviar()
    }else{
        console.log("else")
        document.getElementById("codigo").getElementsByTagName("h2")[0].style.display = "block"
    }
}

function addUnidadePedido(event){
    let parent = event.currentTarget.parentNode
    let num = parent.querySelector("input[type=\"text\"]")
    if(num.value == "") num.value = 0
    num.value = Number.parseInt(num.value) + 1
    if(!Object.hasOwn(comanda,tipo)) comanda[tipo] = {}
    comanda[tipo][parent.parentElement.getElementsByTagName("h1")[0].textContent] = num.value
    document.getElementById("quantidadeProdutos").textContent =
        String(Number(document.getElementById("quantidadeProdutos").textContent) + 1)
    document.getElementById("continuar").toggleAttribute("disabled",false)
    console.log(JSON.stringify(comanda))
}

function removeUnidadePedido(event){
    let parent = event.currentTarget.parentNode
    let num = parent.querySelector("input[type=\"text\"]")
    let unidades = Number.parseInt(num.value)
    if(unidades != 0 && !isNaN(unidades)){
        num.value = Number.parseInt(num.value) - 1
        if(unidades == 1){
            delete comanda[tipo][parent.parentElement.getElementsByTagName("h1")[0].textContent]
            if(Object.keys(comanda[tipo]).length == 0) delete comanda[tipo]
            if(document.getElementById("quantidadeProdutos").textContent == "1"){
                document.getElementById("continuar").toggleAttribute("disabled",true)
            }
        }else {
            comanda[tipo][parent.parentElement.getElementsByTagName("h1")[0].textContent] = num.value
        }
        console.log(JSON.stringify(comanda))
        document.getElementById("quantidadeProdutos").textContent =
            String(Number(document.getElementById("quantidadeProdutos").textContent) - 1)
    }
}
function quantidadeAlterada(event){
    let target = event.currentTarget
    if(target.value == ""){
        if(Object.hasOwn(comanda,tipo)) {
            if (Object.hasOwn(comanda[tipo], target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent)) {
                document.getElementById("quantidadeProdutos").textContent =
                    String(Number(document.getElementById("quantidadeProdutos").textContent) -
                        Number(comanda[tipo][target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent]))
                delete comanda[tipo][target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent]
            }
        }
        if(document.getElementById("quantidadeProdutos").textContent == "0"){
            document.getElementById("continuar").toggleAttribute("disabled",true)
        }
        return
    }
    if(!Object.hasOwn(comanda,tipo)) comanda[tipo] = {}
    else if(Object.hasOwn(comanda[tipo], target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent)) {
        document.getElementById("quantidadeProdutos").textContent =
            String(Number(document.getElementById("quantidadeProdutos").textContent) -
                Number(comanda[tipo][target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent]))
    }
    comanda[tipo][target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent] = target.value
    document.getElementById("quantidadeProdutos").textContent =
        String(Number(document.getElementById("quantidadeProdutos").textContent) +
            Number(comanda[tipo][target.parentElement.parentElement.getElementsByTagName("h1")[0].textContent]))
    document.getElementById("continuar").toggleAttribute("disabled",false)
    console.log(JSON.stringify(comanda))
}

function continuar(event){
    if(document.cookie.includes("chave")){
        enviar()
    }else {
        document.getElementById("fog").style.display = "flex"
        document.getElementById("numero").style.display = "grid"
    }
}
function fechar(event){
    document.getElementById("fog").style.display = "none"
    event.currentTarget.parentElement.style.display = "none"
}

for(let n of document.getElementById("tipo").childNodes){
    n.addEventListener("click",tipoClick)
}
for(let n of document.getElementsByClassName("fechar")){
    n.addEventListener("click",fechar)
}

document.getElementById("confirmaForm").addEventListener("submit",enviarCodigo)
document.getElementById("codigo").addEventListener("submit",verificarCodigo)
document.getElementById("continuar").addEventListener("click",continuar)
document.getElementById("cooldown").getElementsByTagName("input")[0].addEventListener("click",enviarCodigo)
obterCardapio().then(renderizaTipo)
