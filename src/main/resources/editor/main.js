//Os dois abaixo sao substituidos pelo thymeleaf
let APIURL = /*[[${APIHOST}]]*/ "http://localhost:8080"
let senha = /*[[${senha}]]*/ ""
let json
let novoJson
let modificacaoPendente = false
let tipo = "Salgados"
let thumbFiles = new Map()
let inputs = 1

/**
 * Da fetch no cardapio e seta ele na variável novoJson
 */
async function obterCardapio(){
    let response = await fetch(APIURL + "/obter-cardapio")
    json = await response.json()
    novoJson = json
    console.log("Cardapio obtido na API.")
    console.log(json);
}

/**
 * Renderiza todos os produtos filhos do objeto especificado pela variavel tipo no cardapio.json
 */
function renderizaTipo(){
    for(let v of Object.keys(json.Cardapio[tipo])){
        let tipoDiv = document.getElementById(tipo.toLowerCase())
        renderizaDiv(v,tipoDiv.getElementsByClassName("add")[0],tipo)
    }
    console.log("Produtos renderizados")
}

/**
 * Renderiza uma div a partir de um objeto json no estilo do cardápio
 * Ex:Bolo:{preco:2,thumb:bolo.jpeg}
 * @param v objeto para renderizar
 * @param prox div que vem depois, o codigo da insertBefore
 * @param tipo tipo(analogo a variavel global) para decidir o container da div
 */
function renderizaDiv(v,prox,tipo){
  let produto = document.getElementById("produtoExemplo").cloneNode(true)
  produto.style.display = "grid"
  let thumb = produto.querySelector("img")
  let thumbNome = json.Cardapio[tipo][v]["thumb"]
  if(thumbNome === "footer.png") thumb.setAttribute("src",APIURL + "/editor/imagens/footer.png")
  else thumb.setAttribute("src",APIURL + "/thumbs/" + json.Cardapio[tipo][v]["thumb"])
  let h1 = produto.querySelector("h1")
  h1.textContent = v
  let h2 = produto.querySelector("h2")
  h2.textContent = json.Cardapio[tipo][v]["preco"]
  let deletar = produto.querySelector(".deletar")
  deletar.addEventListener("click",deletarProduto)
  prox.parentNode.insertBefore(produto,prox)
}

function tipoClick(element){
    if(element.currentTarget.value == tipo) return
    document.getElementById(tipo.toLowerCase()).setAttribute("class","produtosNone")
    console.log(element.currentTarget)
    tipo = element.currentTarget.getAttribute("value")
    document.getElementById(tipo.toLowerCase()).setAttribute("class","produtos")
    if(document.getElementById(tipo.toLowerCase()).childElementCount == 1) {
        renderizaTipo()
    }
}

function addClick(event){
    let add = event.currentTarget
    let parent = add.parentNode
    let novo = document.getElementById("novoGenerico").cloneNode(true)
    novo.removeAttribute("id")
    novo.setAttribute("class","produto novoProduto")
    let input = novo.querySelector(".thumbInput")
    input.setAttribute("id","thumbInput" + inputs)
    novo.querySelector(".thumbLabel").setAttribute("for","thumbInput" + inputs)
    input.addEventListener("change",renderizaImagem)
    inputs++
    novo.querySelector(".novoDeletar").addEventListener("click",deletarProduto)
    novo.style.display = "grid"
    parent.insertBefore(novo,add)
    modificacaoPendente=true
}

function deletarProduto(event){
    let target = event.currentTarget
    let parent = target.parentNode
    if(target.getAttribute("class") !== "produto novoProduto"){
        modificacaoPendente = true
    }
    parent.remove()
    delete novoJson.Cardapio[tipo][parent.querySelector("h1").textContent]
    console.log(novoJson.Cardapio[tipo])
}


function renderizaImagem(event){
  let input = event.currentTarget
  let files = input.files
  if(files.length){
    let thumb = input.parentNode.querySelector(".thumb")
    input.parentNode.parentNode.parentNode.setAttribute("thumb",files[0].name)
    thumbFiles.set(files[0].name,files[0])
    thumb.src = URL.createObjectURL(files[0])
    thumb.hidden = false
    input.parentNode.querySelector(".thumbLabel").style.display = "none"
  }
}

document.getElementById("salvar").addEventListener("click",async ()=>{
    let novos = document.getElementsByClassName("novoProduto")
    if(modificacaoPendente){
        document.getElementById("menu").getElementsByTagName("div")[0].style.removeProperty("align-items")
        document.getElementsByClassName("engrenagem")[0].removeAttribute("style")
    }
    while (novos.length) {
        let v = novos[0]
        console.log(v)
        let nome = v.querySelector(".editavelH1").value
        let preco = Number(v.querySelector(".editavelH2").value)
        console.log(preco)
        if (nome == "" || preco == 0 || Number.isNaN(preco)) {
            v.style.border = "solid red"
            document.getElementById("falha").removeAttribute("style")
            document.getElementsByClassName("engrenagem")[0].style.display = "none"
            document.getElementById("menu").getElementsByTagName("div")[0].style.alignItems = "center"
            return
        }
        let id = v.parentElement.getAttribute("id")
        let tipo = id.charAt(0).toUpperCase() + id.substring(1)
        let thumbNome = v.getAttribute("thumb")
        if(thumbNome !== "") {
            novoJson.Cardapio[tipo][nome] = {"preco": preco, "thumb": thumbNome}
            await fetch(APIURL + "/enviarThumb?nome=" + thumbNome + "&senha=" + senha,
                {method: "POST", body: thumbFiles.get(thumbNome)})
        }else novoJson.Cardapio[tipo][nome] = {"preco": preco,"thumb":"footer.png"}
        console.log(novoJson.Cardapio[tipo])
        renderizaDiv(nome, v, tipo)
        v.remove()
    }
    if(modificacaoPendente) {
        document.getElementById("falha").style.display = "none"
        await fetch(APIURL + "/atualizarJson?senha=" + senha,
            {method: "POST", body: JSON.stringify(novoJson)})
        document.getElementsByClassName("engrenagem")[0].style.display = "none"
        document.getElementById("menu").getElementsByTagName("div")[0].style.alignItems = "center"
        document.getElementById("check").removeAttribute("style")
        modificacaoPendente = false
        setTimeout(() => {
            document.getElementById("check").style.display = "none"
        }, 3000)
    }
})

obterCardapio().then(renderizaTipo)

for(let n of document.getElementById("tipo").childNodes){
  n.addEventListener("click",tipoClick)
}
for(let v of document.getElementsByClassName("add")){
  v.addEventListener("click",addClick)    
}