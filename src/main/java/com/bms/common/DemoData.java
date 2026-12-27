package com.bms.common;

import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/** Sample business with a year of records, for lower environments only. Off unless bms.demo-data.enabled=true. */
@Component @Order(100) @ConditionalOnProperty(name="bms.demo-data.enabled", havingValue="true")
public class DemoData implements ApplicationRunner {
  private final JdbcTemplate db; private final PasswordEncoder encoder; private final TransactionTemplate tx; private final String password;
  public DemoData(JdbcTemplate db, PasswordEncoder e, TransactionTemplate tx, @org.springframework.beans.factory.annotation.Value("${bms.demo-data.password:}") String pw) { this.db=db; encoder=e; this.tx=tx; password=pw; }

  @Override public void run(ApplicationArguments args) {
    if (password.length() < 8) throw new IllegalStateException("Set DEMO_DATA_PASSWORD (8+ characters) to load demo data.");
    if (db.queryForObject("select count(*) from audit_log where action='DEMO_DATA_LOADED'", Integer.class) > 0) return;
    tx.executeWithoutResult(x -> load());
  }

  private void load() {
    // Same sequence and numbering scheme as real businesses, so nothing can collide.
    long b = db.queryForObject("insert into business(name,code) values('Demo Studio',nextval('business_code_seq')) returning id", Long.class);
    int code = db.queryForObject("select code from business where id=" + b, Integer.class);
    String hash = encoder.encode(password);
    run("insert into employee_role(business_id,name) select #,unnest(array['Video Editor','Designer','Marketer'])", b);
    db.update("insert into app_user(business_id,login_id,user_no,name,password_hash,role,must_change_password) values(?,?,10001,'Demo Admin',?,'ADMIN',false)", b, code + "10001", hash);
    db.update("insert into app_user(business_id,login_id,user_no,name,password_hash,role,must_change_password,employee_role_id,salary,joined_on) "
      + "select ?,?||(10001+i),10001+i,(array['Asha','Ravi','Meena','Karthik','Divya'])[i],?,'EMPLOYEE',false,(select min(id)+(i%3) from employee_role where business_id=?),25000+i*2000,current_date-400 from generate_series(1,5) i", b, Integer.toString(code), hash, b);
    run("update business set next_user_no=10007 where id=#", b);
    run("insert into service(business_id,name) select #,unnest(array['Video Editing','Digital Marketing','Branding'])", b);
    run("insert into client(business_id,name,status) select #,'Demo Client '||i,'ONGOING' from generate_series(1,12) i", b);
    run("insert into client_service select c.id,s.id,# from client c join service s on s.business_id=c.business_id where c.business_id=#", b);
    run("insert into project(business_id,client_id,service_id,name,status,quantity,approx_amount,start_date,end_date) "
      + "select #,(select min(id)+((i-1)%12) from client where business_id=#),(select min(id)+(i%3) from service where business_id=#),'Demo Project '||i,"
      + "case when i<=18 then 'CLOSED' else 'ONGOING' end,5,20000+i*1000,current_date-(375-i*15),current_date-(330-i*15) from generate_series(1,24) i", b);
    run("insert into project_member select p.id,u.id,# from project p join app_user u on u.business_id=p.business_id and u.role='EMPLOYEE' where p.business_id=#", b);
    run("insert into task(business_id,project_id,assignee_id,sequence_no,title,due_date,status) "
      + "select #,p.id,(select min(id)+((p.id+n)%5) from app_user where business_id=# and role='EMPLOYEE'),n,p.name||' - Task '||n,p.end_date,"
      + "case when p.status='CLOSED' then 'CLOSED' else (array['ASSIGNED','IN_PROGRESS','PENDING_APPROVAL','ASSIGNED','CLOSED'])[n] end "
      + "from project p cross join generate_series(1,5) n where p.business_id=#", b);
    run("insert into task_comment(business_id,task_id,author_id,body) select #,t.id,t.assignee_id,'Draft shared for review.' from task t where t.business_id=# and t.sequence_no=1", b);
    run("insert into payment(business_id,project_id,amount,received_on,description,created_by,status) "
      + "select #,p.id,10000+n*1500,least(p.start_date+n*10,current_date),'Instalment '||n,(select id from app_user where business_id=# and user_no=10001),"
      + "case when p.status='ONGOING' and n=2 then 'PENDING' else 'RECEIVED' end from project p cross join generate_series(1,2) n where p.business_id=#", b);
    run("insert into spending_category(business_id,name) select #,unnest(array['Rent','Software','Travel'])", b);
    run("insert into spending(business_id,category_id,amount,spent_on,description,created_by) "
      + "select #,c.id,1500+m*100,current_date-m*30,c.name,(select id from app_user where business_id=# and user_no=10001) from spending_category c cross join generate_series(0,11) m where c.business_id=#", b);
    run("insert into schedule(business_id,name,start_date,end_date,created_by) select #,'Demo campaign '||m,current_date-330+m*30,current_date-320+m*30,"
      + "(select id from app_user where business_id=# and user_no=10001) from generate_series(0,12) m", b);
    run("update task set assigned_at=now() where business_id=# and assignee_id is not null", b);
    run("update task set submitted_by=assignee_id,submitted_at=now() where business_id=# and status='PENDING_APPROVAL'", b);
    run("insert into audit_log(business_id,action) values(#,'DEMO_DATA_LOADED')", b);
    org.slf4j.LoggerFactory.getLogger(DemoData.class).info("Demo data loaded. Admin login ID: {}10001, employee IDs: {}10002 to {}10006", code, code, code);
  }

  private void run(String sql, long businessId) { db.execute(sql.replace("#", Long.toString(businessId))); }
}
