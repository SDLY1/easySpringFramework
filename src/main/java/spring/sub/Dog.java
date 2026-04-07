package spring.sub;

import spring.Autowired;
import spring.Component;
import spring.PostConstruct;
import spring.aop.Around;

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
