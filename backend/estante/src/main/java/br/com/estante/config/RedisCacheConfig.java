package br.com.estante.config;

import br.com.estante.dto.AuthorResponseDto;
import br.com.estante.dto.BookPageCacheDto;
import br.com.estante.dto.BookRatingStatsResponseDto;
import br.com.estante.dto.BookResponseDto;
import br.com.estante.dto.GenreResponseDto;
import br.com.estante.dto.UserResponseDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
public class RedisCacheConfig {

    @Bean
    public RedisCacheManager cacheManager(
            RedisConnectionFactory connectionFactory,
            @Value("${app.cache.default-ttl-minutes:10}") long defaultTtlMinutes) {

        JsonMapper mapper = JsonMapper.builder().build();

        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(defaultTtlMinutes))
                .disableCachingNullValues()
                .serializeKeysWith(RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.string()))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(RedisSerializer.json()));

        Map<String, RedisCacheConfiguration> cacheConfigs = new HashMap<>();

        cacheConfigs.put("genres", typedConfig(defaultConfig, Duration.ofHours(1), mapper, listType(mapper, GenreResponseDto.class)));
        cacheConfigs.put("genreById", typedConfig(defaultConfig, Duration.ofHours(1), mapper, singleType(mapper, GenreResponseDto.class)));

        cacheConfigs.put("authors", typedConfig(defaultConfig, Duration.ofMinutes(30), mapper, listType(mapper, AuthorResponseDto.class)));
        cacheConfigs.put("authorById", typedConfig(defaultConfig, Duration.ofMinutes(30), mapper, singleType(mapper, AuthorResponseDto.class)));

        cacheConfigs.put("bookById", typedConfig(defaultConfig, Duration.ofMinutes(15), mapper, singleType(mapper, BookResponseDto.class)));
        cacheConfigs.put("bookSearch", typedConfig(defaultConfig, Duration.ofMinutes(10), mapper, singleType(mapper, BookPageCacheDto.class)));
        cacheConfigs.put("bookStats", typedConfig(defaultConfig, Duration.ofMinutes(10), mapper, singleType(mapper, BookRatingStatsResponseDto.class)));

        cacheConfigs.put("userById", typedConfig(defaultConfig, Duration.ofMinutes(10), mapper, singleType(mapper, UserResponseDto.class)));
        cacheConfigs.put("userByUsername", typedConfig(defaultConfig, Duration.ofMinutes(10), mapper, singleType(mapper, UserResponseDto.class)));

        return RedisCacheManager.builder(connectionFactory)
                .cacheDefaults(defaultConfig)
                .withInitialCacheConfigurations(cacheConfigs)
                .transactionAware()
                .build();
    }

    private static RedisCacheConfiguration typedConfig(
            RedisCacheConfiguration baseConfig,
            Duration ttl,
            JsonMapper mapper,
            JavaType type) {
        return baseConfig
                .entryTtl(ttl)
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(jsonSerializer(mapper, type)));
    }

    private static JavaType singleType(JsonMapper mapper, Class<?> clazz) {
        return mapper.getTypeFactory().constructType(clazz);
    }

    private static JavaType listType(JsonMapper mapper, Class<?> elementClass) {
        return mapper.getTypeFactory().constructCollectionType(List.class, elementClass);
    }

    private static RedisSerializer<Object> jsonSerializer(JsonMapper mapper, JavaType type) {
        return new RedisSerializer<>() {
            @Override
            public byte[] serialize(Object value) throws SerializationException {
                if (value == null) {
                    return new byte[0];
                }
                try {
                    return mapper.writeValueAsBytes(value);
                } catch (RuntimeException e) {
                    throw new SerializationException("Erro ao serializar valor para JSON no Redis", e);
                }
            }

            @Override
            public Object deserialize(byte[] bytes) throws SerializationException {
                if (bytes == null || bytes.length == 0) {
                    return null;
                }
                try {
                    return mapper.readValue(bytes, type);
                } catch (RuntimeException e) {
                    throw new SerializationException("Erro ao desserializar JSON do Redis", e);
                }
            }
        };
    }
}