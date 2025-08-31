package nnnmc.seanet.stealth.config;

import org.easymock.EasyMockRunner;
import org.junit.runner.RunWith;
import org.junit.Test;
import org.onosproject.net.DeviceId;

import java.util.*;

import static org.junit.Assert.*;

/**
 * <pre>
 *
 * <pre/>
 *
 * @author liqiang
 * @date 2023/11/22
 * @since SeaCentralCtl 1.4.0
 **/
@RunWith(EasyMockRunner.class)
public class StealthConfigObjectTest {
    @Test
    public void  test_getDeviceIds(){
        StealthConfigObject configObject = new StealthConfigObject(null, 0 , 0,0);
        DeviceId deviceId = DeviceId.deviceId("pof:000000000000008e");
        Set<DeviceId> deviceIds = new HashSet<>();
        deviceIds.add(deviceId);
        configObject.setDeviceIds(deviceIds);
        assertEquals(deviceIds, configObject.getDeviceIds());
    }

    @Test
    public void  test_getSeaId(){
        String seaId = "stealthTestSeaId";
        StealthConfigObject configObject = new StealthConfigObject(seaId, 0 , 0,0);
        assertEquals(configObject.getSeaId(), seaId);
    }


    @Test
    public void  test_probDenominator(){
        int probDenominator = 100;
        StealthConfigObject configObject = new StealthConfigObject(null, 0 , probDenominator,0);
        assertEquals(configObject.getProbDenominator(), probDenominator);
        probDenominator++;
        configObject.setProbDenominator(probDenominator);
        assertEquals(configObject.getProbDenominator(), probDenominator);
    }


    @Test
    public void  test_probNumerator(){
        int probNumerator = 55;
        StealthConfigObject configObject = new StealthConfigObject(null, probNumerator , 0,0);
        assertEquals(configObject.getProbNumerator(), probNumerator);
        probNumerator++;
        configObject.setProbNumerator(probNumerator);
        assertEquals(configObject.getProbNumerator(), probNumerator);
    }


    @Test
    public void  test_nextNodeNum(){
        int nextNodeNum = 9;
        StealthConfigObject configObject = new StealthConfigObject(null, 0 , 0,nextNodeNum);
        assertEquals(configObject.getNextNodeNum(), nextNodeNum);
        nextNodeNum++;
        configObject.setNextNodeNum(nextNodeNum);
        assertEquals(configObject.getNextNodeNum(), nextNodeNum);
    }



    @Test
    public void  test_isUpdateProb(){
        StealthConfigObject configObject = new StealthConfigObject(null, 100 , 50,0);
        StealthConfigObject configObject1 = new StealthConfigObject(null, 101 , 50,0);
        StealthConfigObject configObject2 = new StealthConfigObject(null, 100 , 51,0);
        StealthConfigObject configObject3 = new StealthConfigObject(null, 102 , 52,0);
        assertTrue(configObject.isUpdateProb(configObject1));
        assertTrue(configObject.isUpdateProb(configObject2) );
        assertTrue(configObject.isUpdateProb(configObject3));
    }


    @Test
    public void  test_isUpdateNextNodeNum(){
        StealthConfigObject configObject = new StealthConfigObject(null, 0 , 0,1);
        StealthConfigObject configObject1 = new StealthConfigObject(null, 0 , 0,2);
        assertTrue(configObject.isUpdateNextNodeNum(configObject1));

    }
    class Person {
        private String name;
        private int age;
        private String password;

        public Optional<String> getName() {
            return Optional.ofNullable(name);
        }

        public Optional<Integer> getAge() {
            return Optional.ofNullable(age);
        }

        public Optional<String> getPassword() {
            return Optional.ofNullable(password);
        }
        Person(String name, int age){
            this.name = name;
            this.age = age;
        }
        // normal constructors and setters
    }


    @Test
    public void givenOptional_whenFlatMapWorks_thenCorrect2() {
        Person person = new Person("john", 26);
        Optional<Person> personOptional = Optional.of(person);

        Optional<Optional<String>> nameOptionalWrapper
                = personOptional.map(Person::getName);
        Optional<String> nameOptional
                = nameOptionalWrapper.orElseThrow(IllegalArgumentException::new);
        String name1 = nameOptional.orElse("");
        assertEquals("john", name1);

        String name = personOptional
                .flatMap(Person::getName)
                .orElse("");
        assertEquals("john", name);
    }
}
