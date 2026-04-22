package com.example.rural_education_platform.assembler;

import com.example.rural_education_platform.dto.StudentDTO;
import com.example.rural_education_platform.dto.UserDTO;
import com.example.rural_education_platform.vo.parent.ParentChildRowVO;
import com.example.rural_education_platform.vo.teacher.TeacherStudentRowVO;
import org.springframework.stereotype.Component;

@Component
public class StudentViewAssembler {

    public ParentChildRowVO toParentChildRow(StudentDTO studentDTO) {
        ParentChildRowVO row = new ParentChildRowVO();
        if (studentDTO == null) {
            return row;
        }
        row.setStudent(studentDTO);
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

    public TeacherStudentRowVO toTeacherStudentRow(StudentDTO studentDTO, String matchStatus) {
        TeacherStudentRowVO row = new TeacherStudentRowVO();
        if (studentDTO == null) {
            return row;
        }
        row.setStudent(studentDTO);
        UserDTO user = studentDTO.getUser();
        row.setId(studentDTO.getId());
        row.setUsername(user == null ? null : user.getUsername());
        row.setName(user == null ? null : user.getName());
        row.setGrade(studentDTO.getGrade());
        row.setSchool(studentDTO.getSchool());
        row.setPsychologicalStatus(studentDTO.getPsychologicalStatus());
        row.setMatchStatus(matchStatus);
        return row;
    }
}
