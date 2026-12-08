package org.nicebolos.dataaaccesslayer;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.types.Expiration;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@Component
/**
 * Data Access Object para interagir com o Redis(banco de dados do projeto),
 * a classe usa as abstrações RedisTemplate do spring para fazer tudo.
 */
public class RedisDAO {
    RedisTemplate<String,String> codigoTemplate;
    RedisTemplate<String,String> chaveTemplate;
    public RedisDAO(@Qualifier("codigoFactory") LettuceConnectionFactory codigoFactory,
                    @Qualifier("chaveFactory") LettuceConnectionFactory chaveFactory){
        codigoTemplate = new RedisTemplate<>();
        codigoTemplate.setConnectionFactory(codigoFactory);
        codigoTemplate.setDefaultSerializer(new StringRedisSerializer());
        codigoTemplate.afterPropertiesSet();
        chaveTemplate = new RedisTemplate<>();
        chaveTemplate.setConnectionFactory(chaveFactory);
        chaveTemplate.setDefaultSerializer(new StringRedisSerializer());
        chaveTemplate.afterPropertiesSet();
    }

    /**
     * Salva um codigo no banco de dados, ligando ele a um telefone, os codigos expiram em 60 segundos.
     * Alem disso, salva o chatId do numero, para que futuramente ele possa ser salvado junto com a chave
     * do usuario.
     */
    public void saveCodigo(String telefone,int codigo,String chatId){
        codigoTemplate.opsForHash().put(telefone,"codigo",Integer.toString(codigo));
        codigoTemplate.opsForHash().put(telefone,"chatId",chatId);
        codigoTemplate.expire(telefone,Expiration.seconds(60));
    }

    /**
     * Verifica se o codigo existe e se é valido
     * @return Optional com o chatId do codigo, se for valido, ou Optional
     * vazia se não for válido.
     */
    public Optional<String> codigoValido(String telefone, String codigo){
        String chatId;
        String value = (String)codigoTemplate.opsForHash().get(telefone,"codigo");
        if(value == null) return Optional.empty();
        boolean valido = value.equals(codigo);
        if(valido){
            chatId = (String)codigoTemplate.opsForHash().get(telefone,"chatId");
            codigoTemplate.delete(telefone);
            return Optional.of(chatId);
        }
        return Optional.empty();
    }

    public boolean codigoExists(String telefone){
        return codigoTemplate.opsForHash().get(telefone,"codigo") != null;
    }

    /**
     * Salva a chave do usuario no banco, expirando ela em dois dias.
     */
    public void saveChave(String telefone,int chave,String chatId){
        chaveTemplate.opsForHash().put(telefone, "chave",Integer.toString(chave));
        chaveTemplate.opsForHash().put(telefone, "chatId",chatId);
        chaveTemplate.opsForHash().put(telefone, "ultimoPedido","0");
        chaveTemplate.expire(telefone,Expiration.from(2, TimeUnit.DAYS));
    }

    /**
     * Verifica se a chave existe e se é valida para o telefone
     * @return Optional com o chatId, ou se nao for valida, Optional vazia
     */
    public Optional<String> chaveValida(String telefone, String chave){
        String value = (String)chaveTemplate.opsForHash().get(telefone,"chave");
        if(value == null) return Optional.empty();
        if(value.equals(chave)){
            String chatId = (String) chaveTemplate.opsForHash().get(telefone, "chatId");
            return Optional.of(chatId);
        }
        return Optional.empty();
    }

    public void setUltimoPedido(String telefone){
        chaveTemplate.opsForHash().put(telefone, "ultimoPedido",Long.toString(System.currentTimeMillis()/1000L));
    }

    public long getUltimoPedido(String telefone){
        return Long.parseLong((String)chaveTemplate.opsForHash().get(telefone,"ultimoPedido"));
    }

    public int getCodigosAtivos(){
        return codigoTemplate.keys("*").size();
    }
}
