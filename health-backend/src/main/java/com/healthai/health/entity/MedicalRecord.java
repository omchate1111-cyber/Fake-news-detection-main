package com.healthai.health.entity;
import jakarta.persistence.*;
@Entity @Table(name="medical_records",indexes=@Index(columnList="user_id"))
public class MedicalRecord extends OwnedEntity {
 @Column(nullable=false,length=160) public String title;
 @Column(nullable=false,length=40) public String category;
 public String fileName; public String contentType; public long size;
 @com.fasterxml.jackson.annotation.JsonIgnore @Lob @Basic(fetch=FetchType.LAZY) @Column(columnDefinition="LONGBLOB") public byte[] content;
}
