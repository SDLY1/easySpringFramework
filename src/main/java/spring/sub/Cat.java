package spring.sub;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.annotation.PostConstruct;
import spring.annotation.Around;

@Component
@Around
public class Cat {
    @Autowired
    private Dog dog;

    @PostConstruct
    public  void init(){
       dog.sout();
    }

    public void sout(){
        System.out.println("------------------------- this is cat");
    }

}
