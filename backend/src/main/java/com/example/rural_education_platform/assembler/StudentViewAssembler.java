package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.DTO.StudentDTO;
import com.example.rural_education_platform.DTO.UserDTO;
import com.example.rural_education_platform.VO.parent.ParentChildRowVO;
import com.example.rural_education_platform.VO.teacher.TeacherStudentRowVO;
import org.springframework.stereotype.Component;

@Component
public class StudentViewAssembler {

    public ParentChildRowVO toParentChildRow(StudentDTO studentDTO) {
        ParentChildRowVO row = new ParentChildRowVO();
        if (studentDTO == null) {
            return row;
        }
        UserDTO user = studentDTO.getUser();
        row.setId(studentDTO.getId());
        row.setUsername(user == null ? null : user.getUsername());
        row.setName(user == null ? null : user.getName());
        row.setAge(studentDTO.getAge());
        row.setGrade(studentDTO.getGrade());
        row.setSchool(studentDTO.getSchool());
        row.setLearningNeeds(studentDTO.getLearningNeeds());
        row.setPsychologicalStatus(studentDTO.getPsychologicalStatus());
        return row;
    }

    public TeacherStudentRowVO toTeacherStudentRow(StudentDTO studentDTO) {
        TeacherStudentRowVO row = new TeacherStudentRowVO();
        if (studentDTO == null) {
            return row;
        }
        UserDTO user = studentDTO.getUser();
        row.setId(studentDTO.getId());
        row.setUsername(user == null ? null : user.getUsername());
        row.setName(user == null ? null : user.getName());
        row.setGrade(studentDTO.getGrade());
        row.setSchool(studentDTO.getSchool());
        row.setPsychologicalStatus(studentDTO.getPsychologicalStatus());
        return row;
    }
}
