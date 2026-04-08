package spring.web;

import spring.annotation.*;

@Controller
@RequestMapping("/hello")
@Component
public class HelloController {
    @RequestMapping("/a")
    public String hello(@Param("name") String name,@Param("age") Integer age){
        return "hello";
    }

    @RequestMapping("/json")
    @ResponseBody
    public User json(@Param("name") String name, @Param("age") Integer age){
       User user=new User();
       user.setAge(age);
       user.setName(name);
       return user;
    }
    @RequestMapping("/html")

    public ModelAndView html(@Param("name") String name,@Param("age") Integer age){
        ModelAndView modelAndView = new ModelAndView();
        modelAndView.setValue("index.html");
        modelAndView.getContext().put("name",name);
        modelAndView.getContext().put("age",age.toString());
        return modelAndView;
    }
}
