package com.campus.interview.web;

import com.campus.interview.model.ReportRecord;
import com.campus.interview.service.ReportRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.List;

/**
 * 最小商家后台：报告列表 + 预览 + 删除。
 * 链接生成/二维码/导出/批量操作在后续迭代补充。
 */
@Controller
public class OwnerController {

    private final ReportRepository reportRepository;

    public OwnerController(ReportRepository reportRepository) {
        this.reportRepository = reportRepository;
    }

    @GetMapping("/")
    public String home(Model model) {
        return "redirect:/owner";
    }

    @GetMapping("/owner")
    public String owner(Model model) {
        List<ReportRecord> reports = reportRepository.listReports();
        model.addAttribute("reports", reports);
        return "owner";
    }

    @GetMapping("/owner/preview/{id}")
    public String preview(@PathVariable("id") String id, Model model) {
        ReportRecord report = reportRepository.get(id);
        if (report != null && report.getContentMarkdown() != null) {
            org.commonmark.parser.Parser parser = org.commonmark.parser.Parser.builder().build();
            org.commonmark.node.Node document = parser.parse(report.getContentMarkdown());
            String html = org.commonmark.renderer.html.HtmlRenderer.builder().build().render(document);
            model.addAttribute("reportHtml", html);
        }
        model.addAttribute("report", report);
        return "preview";
    }

    @PostMapping("/owner/delete/{id}")
    public String delete(@PathVariable("id") String id) {
        reportRepository.delete(id);
        return "redirect:/owner";
    }

    @PostMapping("/owner/rename/{id}")
    @ResponseBody
    public String rename(@PathVariable("id") String id, @RequestParam("name") String name) {
        boolean ok = reportRepository.rename(id, name, 40);
        return ok ? "OK" : "FAIL";
    }
}
