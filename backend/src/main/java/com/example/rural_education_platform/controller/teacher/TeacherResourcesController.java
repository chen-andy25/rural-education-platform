package com.example.rural_education_platform.controller.teacher;
import com.example.rural_education_platform.DTO.Result;
import com.example.rural_education_platform.DTO.ResourceDTO;
import com.example.rural_education_platform.DTO.UserContextDTO;
import com.example.rural_education_platform.entity.Teacher;
import com.example.rural_education_platform.mapper.TeacherMapper;
import com.example.rural_education_platform.service.TeachingResourceService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/teacher/resources")
public class TeacherResourcesController {
    @Autowired
    private TeachingResourceService teachingResourceService;

    @Autowired
    private TeacherMapper teacherMapper;

    /**
     * 获取教学资源列表
     * 
     * @param type 资源类型
     * @param keyword 搜索关键词
     * @return 资源列表
     */
    @GetMapping
    public Result getResources(@RequestParam(required = false) String type,
                                                  @RequestParam(required = false) String keyword) {
        // 获取当前登录用户信息
        UserContextDTO currentUser = (UserContextDTO) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        if (currentUser == null) {
            return Result.fail("未登录");
        }

        // 获取教师信息
        QueryWrapper<Teacher> teacherQuery = new QueryWrapper<>();
        teacherQuery.eq("user_id", currentUser.getUserId());
        Teacher teacher = teacherMapper.selectOne(teacherQuery);

        if (teacher == null) {
            return Result.fail("教师信息不存在");
        }

        return teachingResourceService.getTeachingResources(type, keyword, null, null, teacher.getId());
    }

    /**
     * 上传教学资源
     * 
     * @param file 文件
     * @param title 标题
     * @param type 类型
     * @param category 分类
     * @return 上传结果
     */
    @PostMapping
    public Result uploadResource(@RequestParam("file") MultipartFile file,
                                              @RequestParam("title") String title,
                                              @RequestParam("type") String type,
                                              @RequestParam("category") String category) {
        return teachingResourceService.uploadTeachingResources(file, title, type, category, null);
    }

    /**
     * 删除教学资源
     * 
     * @param id 资源ID
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public Result deleteResource(@PathVariable Integer id) {
        return teachingResourceService.deleteTeachingResources(id);
    }

    /**
     * 下载教学资源
     * 
     * @param id 资源ID
     * @return 资源文件
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadResource(@PathVariable Integer id) {
        return teachingResourceService.downloadTeachingResources(id);
    }

}
