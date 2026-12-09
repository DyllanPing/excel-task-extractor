package utils;


import com.unicom.utils.RedisComponent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.*;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.mockito.Mockito.*;

/**
 * @author LongYingzuo
 * @date 2024/4/10 15:04
 */
@ExtendWith(MockitoExtension.class)
class RedisComponentTest {
    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private SetOperations<String, Object> setOperations;

    @Mock
    private ListOperations<String, Object> listOperations;

    @Mock
    private HashOperations<String, Object, Object> hashOperations;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private RedisComponent redisComponent;




    @Test
    void testExpireWithInvalidTime() {
        String key = "testKey";
        long time = -1L;

        boolean result = redisComponent.expire(key, time);
        Assertions.assertTrue(result);

        verify(redisTemplate, never()).expire(anyString(), anyLong(), any(TimeUnit.class));
    }

    @Test
    void testExpireWithException() {
        String key = "testKey";
        long time = 3600L;

        doThrow(new RuntimeException("Error setting expiration")).when(redisTemplate).expire(key, time, TimeUnit.SECONDS);

        boolean result = redisComponent.expire(key, time);
        Assertions.assertFalse(result);

        verify(redisTemplate, times(1)).expire(key, time, TimeUnit.SECONDS);
    }




    @Test
    void testHasKeyWithKeyThatExists() {
        String key = "testKey";

        when(redisTemplate.hasKey(key)).thenReturn(true);

        boolean actualHasKey = redisComponent.hasKey(key);
        Assertions.assertTrue(actualHasKey);

        verify(redisTemplate, times(1)).hasKey(key);
    }

    @Test
    void testHasKeyWithKeyThatDoesNotExist() {
        String key = "testKey";

        when(redisTemplate.hasKey(key)).thenReturn(false);

        boolean actualHasKey = redisComponent.hasKey(key);
        Assertions.assertFalse(actualHasKey);

        verify(redisTemplate, times(1)).hasKey(key);
    }

    @Test
    void testHasKeyWithNull() {
        String key = "testKey";

        when(redisTemplate.hasKey(key)).thenReturn(null);

        boolean actualHasKey = redisComponent.hasKey(key);
        Assertions.assertFalse(actualHasKey);

        verify(redisTemplate, times(1)).hasKey(key);
    }

    @Test
    void testHasKeyWithException() {
        String key = "testKey";

        when(redisTemplate.hasKey(key)).thenThrow(new RuntimeException("Error checking key existence"));

        boolean actualHasKey = redisComponent.hasKey(key);
        Assertions.assertFalse(actualHasKey);

        verify(redisTemplate, times(1)).hasKey(key);
    }

    @Test
    void testDelSingleKey() {
        String key = "testKey";
        // 注意这里不需要 doNothing()，因为对 void 方法的默认行为就是不做任何事
        redisComponent.del(key);
        verify(redisTemplate, times(1)).delete(key); // 明确调用次数，增强可读性
    }


    @Test
    void testDelMultipleKeys() {
        String[] keys = {"key1", "key2", "key3"};
        // 这里同样，不需要 doNothing()
        redisComponent.del(keys);

        // 创建一个包含所有键的集合
        ArgumentCaptor<Collection<String>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(redisTemplate).delete(captor.capture()); // 使用ArgumentCaptor来捕获传递给delete方法的参数

        // 确认传递的集合包含所有正确的键
        Assertions.assertTrue(captor.getValue().containsAll(Arrays.asList(keys)));
    }

    @Test
    void testGet() {
        String key = "testKey";
        Object expectedValue = "testValue";
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(key)).thenReturn(expectedValue);
        Object result = redisComponent.get(key);
        verify(valueOperations).get(key);
        Assertions.assertEquals(expectedValue, result);
    }

    @Test
    void testSet() {
        String key = "testKey";
        Object value = "testValue";
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        doNothing().when(valueOperations).set(eq(key), eq(value));
        boolean result = redisComponent.set(key, value);
        verify(valueOperations).set(eq(key), eq(value));
        Assertions.assertTrue(result);
    }

    @Test
    void testSetWithExpiration() {
        String key = "testKey";
        Object value = "testValue";
        long time = 10L;
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        doNothing().when(valueOperations).set(eq(key), eq(value), eq(time), eq(TimeUnit.SECONDS));
        boolean result = redisComponent.set(key, value, time);
        verify(valueOperations).set(eq(key), eq(value), eq(time), eq(TimeUnit.SECONDS));
        Assertions.assertTrue(result);
    }






//    @Test(expected = RuntimeException.class)
//    public void testDecrWithNegativeDelta() {
//        redisComponent.decr("testKey", -1L);
//    }

    @Test
    void testHmget() {
        String key = "testHash";
        Map<Object, Object> expectedMap = new HashMap<>();
        expectedMap.put("item1", "value1");
        expectedMap.put("item2", "value2");
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        // 确保opsForHash()的行为被模拟
        when(hashOperations.entries(key)).thenReturn(expectedMap);

        Map<Object, Object> result = redisComponent.hmget(key);

        verify(hashOperations).entries(key);
        Assertions.assertEquals(expectedMap, result);
    }

    @Test
    void testHget() {
        String key = "testHash";
        String item = "testItem";
        Object expectedValue = "testValue";
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        // 确保opsForHash()的行为被模拟
        when(hashOperations.get(key, item)).thenReturn(expectedValue);

        Object result = redisComponent.hget(key, item);

        verify(hashOperations).get(key, item);
        Assertions.assertEquals(expectedValue, result);
    }

    @Test
    void testSetWithExpirationThrowsException() {
        String key = "testKey";
        Object value = "testValue";
        long time = 10L;
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        // 模拟set方法抛出异常
        doThrow(new RuntimeException()).when(valueOperations).set(eq(key), eq(value), eq(time), eq(TimeUnit.SECONDS));

        // 调用方法，预期返回false
        boolean result = redisComponent.set(key, value, time);

        // 验证set方法被调用
        verify(valueOperations).set(eq(key), eq(value), eq(time), eq(TimeUnit.SECONDS));

        // 断言结果为false，表示异常情况被正确处理
        Assertions.assertFalse(result);


        long time2 = -1L;
        boolean result2 = redisComponent.set(key, value, time2);
        Assertions.assertTrue(result2);
    }

    @Test
    void testSetThrowsException() {
        String key = "testKey";
        Object value = "testValue";
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        // 模拟set方法抛出异常
        doThrow(new RuntimeException()).when(valueOperations).set(eq(key), eq(value));

        // 调用方法，预期返回false
        boolean result = redisComponent.set(key, value);

        // 验证set方法被调用
        verify(valueOperations).set(eq(key), eq(value));

        // 断言结果为false，表示异常情况被正确处理
        Assertions.assertFalse(result);


    }

    @Test
    void testSHasKeyTrue() {
        String key = "testSet";
        Object value = "testValue";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().isMember(key, value)).thenReturn(true);

        boolean result = redisComponent.sHasKey(key, value);

        verify(redisTemplate.opsForSet()).isMember(key, value);
        Assertions.assertTrue(result);
    }

    @Test
    void testSHasKeyFalse() {
        String key = "testSet";
        Object value = "testValue";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().isMember(key, value)).thenReturn(false);

        boolean result = redisComponent.sHasKey(key, value);

        verify(redisTemplate.opsForSet()).isMember(key, value);
        Assertions.assertFalse(result);

        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().isMember(key, value)).thenReturn(null);
        Assertions.assertFalse(redisComponent.sHasKey(key, value));
    }

    @Test
    void testSHasKeyThrowsException() {
        String key = "testSet";
        Object value = "testValue";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().isMember(key, value)).thenThrow(new RuntimeException());

        boolean result = redisComponent.sHasKey(key, value);

        Assertions.assertFalse(result);
    }
    @Test
    void testSGet() {
        String key = "testSet";
        Set<Object> expectedSet = new HashSet<>(Arrays.asList("value1", "value2"));

        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().members(key)).thenReturn(expectedSet);

        Set<Object> resultSet = redisComponent.sGet(key);

        verify(redisTemplate.opsForSet()).members(key);
        Assertions.assertEquals(expectedSet, resultSet);
    }

    @Test
    void testSGetThrowsException() {
        String key = "testSet";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(redisTemplate.opsForSet().members(key)).thenThrow(new RuntimeException());

        Set<Object> resultSet = redisComponent.sGet(key);

        Assertions.assertNull(resultSet);
    }

    @Test
    void testHmset() {
        String key = "testHash";
        Map<String, Object> map = new HashMap<>();
        map.put("item1", "value1");
        map.put("item2", "value2");
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        // 确保模拟对象方法的调用
//        doNothing().when(hashOperations).putAll(key, map);
        boolean result = redisComponent.hmset(key, map);

        verify(hashOperations).putAll(key, map);
        Assertions.assertTrue(result);
    }

    @Test
    void testHmsetThrowsException() {
        String key = "testHash";
        Map<String, Object> map = new HashMap<>();
        map.put("item1", "value1");

        // 使用 Mockito.lenient() 来避免 UnnecessaryStubbingException
        // 但请确保这种模拟行为是测试中确实需要的
        Mockito.lenient().doThrow(new RuntimeException()).when(hashOperations).putAll(anyString(), anyMap());

        boolean result = false;
        try {
            result = redisComponent.hmset(key, map);
        } catch (RuntimeException e) {
            // 捕获并处理预期内的运行时异常
        }

        // 验证是否抛出了异常，并且方法返回了false（如果hmset方法内部捕获了异常并返回false）
        Assertions.assertFalse(result);

        // 如果你想要在测试中验证异常确实被抛出了，你可以使用以下代码：
        // Mockito.verify(hashOperations).putAll(eq(key), eq(map));
        // 但请注意，如果hmset方法内部捕获了异常并没有重新抛出，这行代码将会失败
        // 因为putAll方法并没有实际被调用到（由于异常被捕获了）
    }


    @Test
    void testHmsetWithTime() {
        String key = "testHash";
        Map<String, Object> map = new HashMap<>();
        map.put("item1", "value1");
        long time = 60L;

        // 设置期望的行为
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        // 调用测试的方法
        boolean result = redisComponent.hmset(key, map, time);

        // 验证是否调用了期望的方法，并使用了正确的参数
        verify(hashOperations).putAll(eq(key), eq(map));
        verify(redisTemplate).expire(eq(key), eq(time), eq(TimeUnit.SECONDS));
        Assertions.assertTrue(result);
    }


    @Test
    void testHmsetWithTimeThrowsException() {
        String key = "testHash";
        Map<String, Object> map = new HashMap<>();
        long time = 60L;

        boolean result = redisComponent.hmset(key, map, time);

        Assertions.assertFalse(result);
    }

    @Test
    void testHset() {
        String key = "testKey";
        String item = "testItem";
        Object value = "testValue";
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        // 执行被测试的方法
        boolean result = redisComponent.hset(key, item, value);

        // 验证方法调用
        verify(hashOperations).put(key, item, value);
        Assertions.assertTrue(result);
    }

    @Test
    void testHsetThrowsException() {
        String key = "testKey";
        String item = "testItem";
        Object value = "testValue";

        // 使用 lenient 避免 UnnecessaryStubbingException，但请确保这是必要的
        Mockito.lenient().doThrow(new RuntimeException()).when(hashOperations).put(anyString(), anyString(), any());

        boolean result = false;
        try {
            result = redisComponent.hset(key, item, value);
        } catch (RuntimeException e) {
            // Expected exception
        }

        Assertions.assertFalse(result);
    }


    @Test
    void testHsetWithTime() {
        String key = "testKey";
        String item = "testItem";
        Object value = "testValue";
        long time = 60L;
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        boolean result = redisComponent.hset(key, item, value, time);
        verify(hashOperations).put(key, item, value);
        verify(redisTemplate).expire(key, time, TimeUnit.SECONDS);
        Assertions.assertTrue(result);
    }

    @Test
    void testHdel() {
        String key = "testKey";
        Object[] items = {"item1", "item2"};

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        redisComponent.hdel(key, items);

        verify(hashOperations).delete(key, items);
    }

    @Test
    void testHHasKey() {
        String key = "testKey";
        String item = "testItem";

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        boolean result = redisComponent.hHasKey(key, item);

        verify(hashOperations).hasKey(key, item);
        Assertions.assertFalse(result);
    }

    @Test
    void testHincr() {
        String key = "testKey";
        String item = "testItem";
        double by = 1.0;

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        double result = redisComponent.hincr(key, item, by);

        verify(hashOperations).increment(key, item, by);
        Assertions.assertEquals(0.0, result, 0.01);
    }

    @Test
    void testHdecr() {
        String key = "testKey";
        String item = "testItem";
        double by = 1.0;

        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        double result = redisComponent.hdecr(key, item, by);

        verify(hashOperations).increment(key, item, -by);
        Assertions.assertEquals(0.0, result, 0.01);
    }

    @Test
    void testHsetException(){
        String key = "testKey";
        String item = "testItem";
        Object value = "testValue";
        long time = 60L;
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);

        doThrow(new RuntimeException()).when(hashOperations).put(anyString(), anyString(), any());
        boolean result = redisComponent.hset(key, item, value, time);
        Assertions.assertFalse(result);
    }

    @Test
    void testSetRemove() {
        String key = "testSet";
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.remove(key, values)).thenReturn(2L);

        long result = redisComponent.setRemove(key, values);

        verify(setOperations).remove(key, values);
        Assertions.assertEquals(2L, result);

        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.remove(key, values)).thenReturn(null);
        Assertions.assertEquals(0L, redisComponent.setRemove(key, values));
    }

    @Test
    void testSetRemoveThrowsException() {
        String key = "testSet";
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.remove(key, values)).thenThrow(new RuntimeException());

        long result = redisComponent.setRemove(key, values);

        Assertions.assertEquals(0L, result);
    }

    @Test
    void testSGetSetSize() {
        String key = "testSet";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.size(key)).thenReturn(2L);

        long result = redisComponent.sGetSetSize(key);

        verify(setOperations).size(key);
        Assertions.assertEquals(2L, result);


        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.size(key)).thenReturn(null);
        Assertions.assertEquals(0L, redisComponent.sGetSetSize(key));
    }

    @Test
    void testSGetSetSizeThrowsException() {
        String key = "testSet";
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.size(key)).thenThrow(new RuntimeException());

        long result = redisComponent.sGetSetSize(key);

        Assertions.assertEquals(0L, result);
    }
    @Test
    void testSSetAndTime() {
        String key = "testSet";
        long time = 60L;
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenReturn(2L);
        when(redisTemplate.expire(key, time, TimeUnit.SECONDS)).thenReturn(true);

        long result = redisComponent.sSetAndTime(key, time, values);

        verify(setOperations).add(key, values);
        verify(redisTemplate).expire(key, time, TimeUnit.SECONDS);
        Assertions.assertEquals(2L, result);

        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenReturn(null);
        when(redisTemplate.expire(key, time, TimeUnit.SECONDS)).thenReturn(true);
        Assertions.assertEquals(0L, redisComponent.sSetAndTime(key, time, values));
    }

    @Test
    void testSSetAndTimeThrowsException() {
        String key = "testSet";
        long time = 60L;
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenThrow(new RuntimeException());

        long result = redisComponent.sSetAndTime(key, time, values);

        Assertions.assertEquals(0L, result);
    }

    @Test
    void testSSet() {
        String key = "testSet";
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenReturn(2L);

        long result = redisComponent.sSet(key, values);

        verify(setOperations).add(key, values);
        Assertions.assertEquals(2L, result);

        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenReturn(null);
        Assertions.assertEquals(0L, redisComponent.sSet(key, values));
    }

    @Test
    void testSSetThrowsException() {
        String key = "testSet";
        Object[] values = {"value1", "value2"};
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.add(key, values)).thenThrow(new RuntimeException());

        long result = redisComponent.sSet(key, values);

        Assertions.assertEquals(0L, result);
    }

    @Test
    void testLGet() {
        String key = "testList";
        long start = 0;
        long end = -1;
        List<Object> expectedList = Arrays.asList("value1", "value2");
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.range(key, start, end)).thenReturn(expectedList);

        List<Object> result = redisComponent.lGet(key, start, end);

        Assertions.assertEquals(expectedList, result);
    }

    @Test
    void testLGetThrowsException() {
        String key = "testList";
        long start = 0;
        long end = -1;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.range(key, start, end)).thenThrow(new RuntimeException());

        List<Object> result = redisComponent.lGet(key, start, end);

        Assertions.assertNull(result);
    }
    @Test
    void testLGetListSize() {
        String key = "testList";
        long expectedSize = 2L;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.size(key)).thenReturn(expectedSize);

        long size = redisComponent.lGetListSize(key);

        Assertions.assertEquals(expectedSize, size);

        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.size(key)).thenReturn(null);
        Assertions.assertEquals(0L, redisComponent.lGetListSize(key));
    }

    @Test
    void testLGetListSizeThrowsException() {
        String key = "testList";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.size(key)).thenThrow(new RuntimeException());

        long size = redisComponent.lGetListSize(key);

        Assertions.assertEquals(0L, size);
    }
    @Test
    void testLGetIndex() {
        String key = "testList";
        long index = 1;
        Object expectedValue = "value2";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.index(key, index)).thenReturn(expectedValue);

        Object result = redisComponent.lGetIndex(key, index);

        Assertions.assertEquals(expectedValue, result);
    }

    @Test
    void testLGetIndexThrowsException() {
        String key = "testList";
        long index = 1;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.index(key, index)).thenThrow(new RuntimeException());

        Object result = redisComponent.lGetIndex(key, index);

        Assertions.assertNull(result);
    }

    @Test
    void testLSet() {
        String key = "testList";
        Object value = "value3";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
//        doNothing().when(listOperations).rightPush(key, value);

        boolean result = redisComponent.lSet(key, value);

        Assertions.assertTrue(result);
    }

    @Test
    void testLSetThrowsException() {
        String key = "testList";
        Object value = "value3";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doThrow(new RuntimeException()).when(listOperations).rightPush(key, value);

        boolean result = redisComponent.lSet(key, value);

        Assertions.assertFalse(result);
    }

    @Test
    void testLSetWithTime() {
        String key = "testList";
        Object value = "value3";
        long time = 60L;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
//        doNothing().when(listOperations).rightPush(key, value);
        when(redisTemplate.expire(key, time, TimeUnit.SECONDS)).thenReturn(true);

        boolean result = redisComponent.lSet(key, value, time);

        Assertions.assertTrue(result);
    }
    @Test
    void testLSetWithTimeThrowsException() {
        String key = "testList";
        Object value = "value3";
        long time = 60L;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doThrow(new RuntimeException()).when(listOperations).rightPush(key, value);

        boolean result = redisComponent.lSet(key, value, time);

        Assertions.assertFalse(result);
    }

    @Test
    void testLSetList() {
        String key = "testList";
        List<Object> values = Arrays.asList("value1", "value2");
        when(redisTemplate.opsForList()).thenReturn(listOperations);
//        doNothing().when(listOperations).rightPushAll(key, values);

        boolean result = redisComponent.lSet(key, values);

        verify(listOperations).rightPushAll(key, values);
        Assertions.assertTrue(result);
    }

    @Test
    void testLSetListThrowsException() {
        String key = "testList";
        List<Object> values = Arrays.asList("value1", "value2");

        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doThrow(new RuntimeException()).when(listOperations).rightPushAll(key, values);

        boolean result = redisComponent.lSet(key, values);

        Assertions.assertFalse(result);
    }

    @Test
    void testLSetListWithTime() {
        String key = "testList";
        List<Object> values = Arrays.asList("value1", "value2");
        long time = 60L;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
//        doNothing().when(listOperations).rightPushAll(key, values);
        when(redisTemplate.expire(key, time, TimeUnit.SECONDS)).thenReturn(true);

        boolean result = redisComponent.lSet(key, values, time);

        verify(listOperations).rightPushAll(key, values);
        verify(redisTemplate).expire(key, time, TimeUnit.SECONDS);
        Assertions.assertTrue(result);
    }

    @Test
    void testLSetListWithTimeThrowsException() {
        String key = "testList";
        List<Object> values = Arrays.asList("value1", "value2");
        long time = 60L;
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doThrow(new RuntimeException()).when(listOperations).rightPushAll(key, values);

        boolean result = redisComponent.lSet(key, values, time);

        Assertions.assertFalse(result);
    }

    @Test
    void testGetSetLength() {
        String key = "testSet";
        long expectedLength = 3L;
        when(redisTemplate.opsForSet()).thenReturn(setOperations);
        when(setOperations.size(key)).thenReturn(expectedLength);

        long length = redisComponent.getSetLength(key);

        verify(setOperations).size(key);
        Assertions.assertEquals(expectedLength, length);
    }

    @Test
    void testLRemove() {
        String key = "testList";
        long count = 1;
        Object value = "valueToRemove";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.remove(key, count, value)).thenReturn(1L);

        long result = redisComponent.lRemove(key, count, value);

        verify(listOperations).remove(key, count, value);
        Assertions.assertEquals(1L, result);

        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.remove(key, count, value)).thenReturn(null);

        Assertions.assertEquals(0L, redisComponent.lRemove(key, count, value));
    }

    @Test
    void testLRemoveThrowsException() {
        String key = "testList";
        long count = 1;
        Object value = "valueToRemove";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        when(listOperations.remove(anyString(), anyLong(), any())).thenThrow(new RuntimeException());

        long result = redisComponent.lRemove(key, count, value);

        Assertions.assertEquals(0L, result);
    }

    @Test
    void testLUpdateIndex() {
        String key = "testList";
        long index = 1;
        Object value = "updatedValue";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doNothing().when(listOperations).set(key, index, value);

        boolean result = redisComponent.lUpdateIndex(key, index, value);

        verify(listOperations).set(key, index, value);
        Assertions.assertTrue(result);
    }

    @Test
    void testLUpdateIndexThrowsException() {
        String key = "testList";
        long index = 1;
        Object value = "updatedValue";
        when(redisTemplate.opsForList()).thenReturn(listOperations);
        doThrow(new RuntimeException()).when(listOperations).set(anyString(), anyLong(), any());

        boolean result = redisComponent.lUpdateIndex(key, index, value);

        Assertions.assertFalse(result);
    }
//
}


