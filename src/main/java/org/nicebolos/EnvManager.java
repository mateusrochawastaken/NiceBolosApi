package org.nicebolos;

import org.apache.juli.logging.Log;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.json.JSONException;
import org.json.JSONObject;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.xml.sax.SAXException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Gerencia os arquivos cardapio.json e nicebolos.xml, criando eles
 * se não existirem e, se existirem, lendo e disponibilizando para
 * outras classes.
 */
@Component
public class EnvManager{

    private JSONObject cardapioJson;
    private Document nicexml;
    private String home;

    public EnvManager(){
        String os = System.getProperty("os.name");
        home = SpringConfig.getHome();
        if(home == null) home = System.getProperty("user.home") + "/.config";
        if(os.startsWith("Windows")){
            home = System.getenv("APPDATA");
        }
        System.setProperty("pedidos",home + "/niceBolos/pedidos.log");
        Logger logger = LogManager.getLogger(EnvManager.class);
        logger.trace("Home:{}", home);
        ClassLoader classloader = Thread.currentThread().getContextClassLoader();
        if(!new File(home + "/niceBolos/cardapio.json").exists()){
            try {
                logger.info("Primeira execução! Criando cardapio.json e nicebolos.xml");
                Path nicebolos = Path.of(home + "/niceBolos/");
                if(!Files.exists(nicebolos)) Files.createDirectory(nicebolos);
                InputStream cardapioStream = classloader.getResourceAsStream("cardapio.json");
                InputStreamReader cardapioReader = new InputStreamReader(cardapioStream);
                String cardapio = cardapioReader.readAllAsString();
                cardapioJson = new JSONObject(cardapio);
                FileWriter cardapioWriter = new FileWriter(home + "/niceBolos/cardapio.json");
                cardapioWriter.write(cardapio);
                cardapioWriter.flush();
                FileWriter xmlWriter = new FileWriter(home + "/niceBolos/nicebolos.xml");
                InputStream niceStream = classloader.getResourceAsStream("nicebolos.xml");
                InputStreamReader niceReader = new InputStreamReader(niceStream);
                xmlWriter.write(niceReader.readAllAsString());
                xmlWriter.flush();
            }catch (IOException e){
                logger.error("Falha ao criar arquivos do cardapio.json ou do nicebolos.xml");
                throw new RuntimeException(e);
            }
        }else{
            try {
                FileReader cardapioReader = new FileReader(home + "/niceBolos/cardapio.json");
                String cardapio = cardapioReader.readAllAsString();
                cardapioJson = new JSONObject(cardapio);
            }catch (IOException e){
                logger.error("Erro ao ler cardapio.json");
                throw new RuntimeException(e);
            }
        }
        try{
            DocumentBuilderFactory df = DocumentBuilderFactory.newInstance();
            DocumentBuilder db = df.newDocumentBuilder();
            nicexml = db.parse(home + "/niceBolos/nicebolos.xml");
        }catch (ParserConfigurationException | SAXException | IOException e){
            logger.error("Erro ao ler nicebolos.xml");
            throw new RuntimeException(e);
        }
        logger.info("Configure a API pela pasta:" + Path.of(home,"nicebolos"));
    }

    public JSONObject getCardapioJson() {
        return cardapioJson;
    }

    public void setCardapioJson(String novoJson) throws IOException {
        FileWriter cardapioWriter = new FileWriter(home + "/niceBolos/cardapio.json");
        cardapioWriter.write(novoJson);
        cardapioWriter.flush();
        cardapioJson = new JSONObject(novoJson);
    }
    public Document getNicexml() {
        return nicexml;
    }
}
