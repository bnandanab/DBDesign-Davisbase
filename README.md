Team Selenium:
axm240039 Akhila Mandalika 
dxj230021 Daarun Jaguva Kannan 
nxb240002 Nanddanaa Bobba 
pxd240006 Pranav Rasikbhai Devani 
pxs240001 Prit Kirtibhai Savani


To run the code:
1. Download the zip file
2. Open windows command prompt
3. Navigate to the project directory
4. Then navigate to the src folder
5. Run the command "javac *.java"
6. Then run "java Main"

OR

1. Download the zip file
2. Open it in any IDE
3. Run Main.java



Commands to test:

create table table1 (id int primary key);
show tables;
insert into table1 values (100);
insert into table1 values (101);
insert into table1 values (102);
select * from table1;
select rowid,* from table1;
select id from table1;
select id from table1 where id>=101;
update table1 set id=1000 where id>100;
update table1 set id=1000 where id<>100;
update table1 set id=1001;
drop table table1;

create table table2 (name text, id int primary key, age int);
insert into table2 values ("name1",11,32);
update table2 set age=20 where id>1;
update table2 set name="name2" where id=11;
delete from table2 where id=11;
select * from table2;

create index table2_age on table2 (age);
drop index table2_age on table2;
