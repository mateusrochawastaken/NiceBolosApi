package org.nicebolos;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.nicebolos.businesslayer.CardapioUtils;
import org.nicebolos.dataaaccesslayer.RedisDAO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.*;
import org.json.JSONObject;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.http.HttpClient;
import java.security.SecureRandom;

@RestController
public class ApiController {

    @Autowired
    CardapioUtils cardapioUtils;

    @Autowired
    RedisDAO redisDAO;

    Logger logger;
    Document nicexml;

    public ApiController(EnvManager manager){
        logger = LogManager.getLogger(ApiController.class);
        nicexml = manager.getNicexml();
    }

    /**
     * Endpoint que envia o pedido para um whatsapp, por enquanto ele valida o pedido e
     * o telefone antes de mandar a mensagem, porém essa segunda validação vai ser trocada
     * pelo futuro sistema de verificação por códigos, que provavelmente vai dar uma chave
     * de autenticação que permite ao usuário usar esse endpoint.
     * @param telefone telefone para enviar
     * @param body JSON com o pedido
     * @return ResponseEntity com o resultado da operação, por enquanto
     * os únicos erros retornados são se o telefone for inválido se o pedido for inválido,
     * ambos HTTP 400.
     */
    @PostMapping("/enviar-comanda")
    public ResponseEntity<String> enviarComanda(@CookieValue(name = "telefone") String telefone,
                                                @RequestBody String body, @CookieValue(name="chave") String chave){
        String key = nicexml.getElementsByTagName("WahaKey").item(0).getTextContent();
        String porta = nicexml.getElementsByTagName("WahaPorta").item(0).getTextContent();
        String session = nicexml.getElementsByTagName("WahaSession").item(0).getTextContent();
        if (cardapioUtils.validarPedido(body)) {
            String msg = cardapioUtils.getMensagem(body);
            logger.trace(msg);
            JSONObject responseBody = new JSONObject();
            String chatId = redisDAO.chaveValida(telefone,chave).orElse(null);
            if(chatId != null){
                long ultimoPedido = redisDAO.getUltimoPedido(telefone);
                if(System.currentTimeMillis()/1000L - ultimoPedido < 60) {
                    return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
                            .body("{\"codigoErro\":5,\"mensagem\":\"Voce ja fez um pedido recentemente, aguarde antes de fazer outro.\"}");
                }
                HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
                RestClient client = RestClient.builder().requestFactory(new JdkClientHttpRequestFactory(httpClient)).build();
                RestClient.RequestBodySpec wahaBodySpec = client.post().uri("http://localhost:" + porta + "/api/sendText")
                    .header("X-Api-Key", key).contentType(MediaType.APPLICATION_JSON);
                responseBody.put("session", session);
                responseBody.put("chatId", chatId);
                responseBody.put("text", msg);
                RestClient.ResponseSpec responseSpec = wahaBodySpec.body(responseBody.toString()).retrieve();
                redisDAO.setUltimoPedido(telefone);
                logger.trace("Status code da coneção com a WAHA:" + responseSpec.toBodilessEntity().getStatusCode());
                return ResponseEntity.status(201).header("Access-Control-Allow-Origin","*").build();
            }else{
                logger.trace("Chave" + chave+  " inválida! para o numero " + telefone);
                return ResponseEntity.badRequest().header("Access-Control-Allow-Origin","*")
                        .header("Content-Type","application/json;charset=utf-8")
                        .body("{\"codigoErro\":3,\"mensagem\":\"Chave " + chave + " inválida! para o numero " + telefone + "\"}");
            }
        } else {
            logger.trace("Pedido inválido, body:\n" + body);
            return ResponseEntity.status(400).header("Access-Control-Allow-Origin","*")
                    .header("Content-Type","application/json;charset=utf-8")
                    .body("{\"codigoErro\":2,\"mensagem\":\"Erro!Pedido inválido!\"}");
        }
    }

    /**
     * Lê e retorna o conteúdo do arquivo cardapio.json, que deve ser um resource acessível pelo classloader.
     */
    @GetMapping("/obter-cardapio")
    public ResponseEntity<String> obterCardapio(){
        try {
            String cardapio;
            ClassLoader classloader = Thread.currentThread().getContextClassLoader();
            InputStreamReader reader = new InputStreamReader(classloader.getResourceAsStream("cardapio.json"));
            cardapio = reader.readAllAsString();
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                    .header("Access-Control-Allow-Origin","*").body(cardapio);
        }catch (Exception e){
            logger.error(e);
            return ResponseEntity.internalServerError().contentType(MediaType.APPLICATION_JSON)
                    .body("{\"mensagem\":\"Erro ao obter cardápio, tente mais tarde ou contate a administração do servidor\"");
        }
    }

    /**
     * Envia um codigo para o whatsapp especificado no parametro telefone, se
     * o envio der certo, salva o codigo no banco de dados
     * @param telefone numero para enviar a mensagem
     * @return Se o server suspeitar que é spam, o numero não existir no whatsapp,
     * ou o numero nao for brasileiro, da HTTP 400,se o server ja estiver mandando muitos codigos,
     * da erro 503, Se enviar a mensagem, da HTTP 201.
     */
    @PostMapping("/enviar-codigo")
    public ResponseEntity<String> enviarCodigo(@RequestParam(name = "telefone") String telefone){
        if(redisDAO.getCodigosAtivos() >= 5){
            return ResponseEntity.status(503).header("Content-Type","application/json;charset=utf-8")
                    .body("{\"codigoErro\":6,\"mensagem\":\"Servidor sobrecarregado, fazemos isso para evitar spam," +
                            "tente novamente daqui a pouco.\"}");
        }
        if(!telefone.startsWith("55")){
            return ResponseEntity.badRequest().header("Content-Type","application/json;charset=utf-8")
                    .body("{\"codigoErro\":7,\"mensagem\":\"Por enquanto, o servidor so aceita telefones brasileiros, fazemos isso para evitar spam\"}");
        }
        String key = nicexml.getElementsByTagName("WahaKey").item(0).getTextContent();
        String porta = nicexml.getElementsByTagName("WahaPorta").item(0).getTextContent();
        String session = nicexml.getElementsByTagName("WahaSession").item(0).getTextContent();
        String existsBody;
        HttpClient httpClient = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();
        RestClient client = RestClient.builder().requestFactory(new JdkClientHttpRequestFactory(httpClient)).build();
        try {
            existsBody = client.get().uri("http://localhost:%s/api/contacts/check-exists?phone=%s&session=%s".formatted(porta,telefone,session))
                    .header("X-Api-Key", key)
                    .retrieve().body(String.class);
        }catch (RestClientResponseException e){
            existsBody = "{\"numberExists\":false}";
        }
        JSONObject existsJSON = new JSONObject(existsBody);
        if(existsJSON.getBoolean("numberExists")) {
            if(redisDAO.codigoExists(telefone)){
                return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
                        .body("{\"codigoErro\":4,\"mensagem\":\"Aguarde antes de enviar mais codigos.\"}");
            }
            SecureRandom secureRandom = new SecureRandom();
            int codigo = secureRandom.nextInt(1111, 10000);
            JSONObject responseBody = new JSONObject();
            RestClient.RequestBodySpec wahaBodySpec = client.post().uri("http://localhost:" + porta + "/api/sendText")
                    .header("X-Api-Key", key).contentType(MediaType.APPLICATION_JSON);
            responseBody.put("session", session);
            responseBody.put("chatId", existsJSON.getString("chatId"));
            responseBody.put("text", "Código de verificação Nice Bolos: " + codigo + "\n" +
                    "*Mensagem gerada automaticamente, se voce nao acessou a Nice Bolos, apenas ignore.");
            RestClient.ResponseSpec responseSpec = wahaBodySpec.body(responseBody.toString()).retrieve();
            if(responseSpec.toBodilessEntity().getStatusCode() == HttpStatusCode.valueOf(201)){
                redisDAO.saveCodigo(telefone,codigo,existsJSON.getString("chatId"));
                return ResponseEntity.status(201).build();
            }else{
                return ResponseEntity.internalServerError().contentType(MediaType.APPLICATION_JSON)
                        .body("{\"mensagem\":\"Não foi possível enviar o código, tente novamente ou contate a administração do servidor\"");
            }
        }else{
            return ResponseEntity.badRequest().contentType(MediaType.APPLICATION_JSON)
                    .body("{\"codigoErro\":1,\"mensagem\":\"O Número " + telefone + " não existe no WhatsApp.\"}");
        }
    }

    /**
     * Verifica se o codigo é válido para um determinado numero de telefone,
     * se for, retorna uma chave que permite que o cliente faça pedidos.
     * @param telefone numero para verificar
     * @param codigo codigo para verificar
     * @return HTTP 200, o que muda é que, se a chave for inválida, o json vai ser chave:null
     */
    @GetMapping("/verificar-codigo")
    public ResponseEntity<String> verificarCodigo(@RequestParam(name = "telefone") String telefone,
                                                  @RequestParam(name = "codigo") String codigo){
        String chatId = redisDAO.codigoValido(telefone,codigo).orElse(null);
        if(chatId != null){
            SecureRandom secureRandom = new SecureRandom();
            int chave = secureRandom.nextInt(100000000, 999999999);
            redisDAO.saveChave(telefone,chave,chatId);
            return ResponseEntity.status(200).contentType(MediaType.APPLICATION_JSON).
                    body("{\"chave\":\"" + chave + "\"}");
        }else{
            return ResponseEntity.status(200).contentType(MediaType.APPLICATION_JSON)
                    .body("{\"chave\":null}");
        }
    }
}
