package spring.sub;

import spring.Autowired;
import spring.Component;
import spring.PostConstruct;
import spring.aop.Around;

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
