package com.healthai.health.service;
import com.healthai.health.entity.*;
import com.healthai.health.repository.*;
import com.healthai.health.dto.*;
import java.util.*;
import java.time.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static com.healthai.health.service.Support.*;

@Service
public class MedicalRecordService {
 private final MedicalRecordRepository repo;
 public MedicalRecordService(MedicalRecordRepository repo){this.repo=repo;}
 public List<MedicalRecordResponse> list(User u,String q,String category){return repo.metadata(u.getId()).stream().filter(r->q==null||r.title().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))).filter(r->category==null||r.category().equalsIgnoreCase(category)).toList();}
 public MedicalRecord get(User u,Long id){return owned(repo.findByIdAndOwnerId(id,u.getId()));}
 public MedicalRecord add(User u,String title,String category,org.springframework.web.multipart.MultipartFile f) throws java.io.IOException {
  require(title!=null&&!title.isBlank()&&title.length()<=160,"Title required (max 160 characters)");
  require(category!=null&&!category.isBlank()&&category.length()<=40,"Category required (max 40 characters)");
  require(f.getSize()>0&&f.getSize()<=5*1024*1024,"File must be 1 byte to 5 MB");
  byte[] b=f.getBytes();String type;
  if(b.length>=5&&b[0]=='%'&&b[1]=='P'&&b[2]=='D'&&b[3]=='F'&&b[4]=='-')type="application/pdf";
  else if(b.length>=8&&(b[0]&255)==137&&b[1]=='P'&&b[2]=='N'&&b[3]=='G'&&b[4]==13&&b[5]==10&&b[6]==26&&b[7]==10)type="image/png";
  else if(b.length>=3&&(b[0]&255)==255&&(b[1]&255)==216&&(b[2]&255)==255)type="image/jpeg";
  else throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Only PDF, PNG and JPEG files are supported");
  MedicalRecord r=new MedicalRecord();r.owner=u;r.title=title;r.category=category;r.contentType=type;r.size=b.length;r.content=b;
  r.fileName="record-"+UUID.randomUUID()+switch(type){case "application/pdf"->".pdf";case "image/png"->".png";default->".jpg";};
  return repo.save(r);
 }
 @Transactional public MedicalRecord update(User u,Long id,MedicalRecordRequest d){var r=get(u,id);r.title=d.title();r.category=d.category();return r;}
 public void delete(User u,Long id){repo.delete(get(u,id));}
}
