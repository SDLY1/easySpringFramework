package spring.sub;

import spring.Autowired;
import spring.Component;
import spring.PostConstruct;

@Component
public class cat {
    @Autowired
    private Dog dog;

    @PostConstruct
    public  void init(){
        System.out.println(dog);
    }

}
