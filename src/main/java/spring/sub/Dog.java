package spring.sub;

import spring.annotation.Autowired;
import spring.annotation.Component;
import spring.annotation.PostConstruct;
import spring.annotation.Around;

@Around
@Component
public class Dog {
    @Autowired
    private Cat cat;
    @PostConstruct
    public  void init(){
        cat.sout();
    }
    public void sout(){
        System.out.println("------------------------- this is dog");
    }
}
