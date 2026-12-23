package com.prescripto.controller;

import com.prescripto.dao.DoctorDAO;
import com.prescripto.model.Doctor;
import com.prescripto.util.SecurityUtil;
import com.prescripto.util.SpecializationCatalog;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

@WebServlet("/doctors")
public class DoctorsServlet extends HttpServlet {
    private final DoctorDAO doctorDAO = new DoctorDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String rawSpeciality = SecurityUtil.trimToNull(request.getParameter("speciality"));
        String query = SecurityUtil.trimToNull(request.getParameter("q"));
        String canonicalSpeciality = rawSpeciality != null ? SpecializationCatalog.getMedicalName(rawSpeciality) : null;

        List<Doctor> doctors = doctorDAO.searchDoctors(query, rawSpeciality);
        request.setAttribute("doctors", doctors);
        request.setAttribute("specializations", SpecializationCatalog.getAll());
        request.setAttribute("specCounts", doctorDAO.getDoctorCountsBySpeciality());
        request.setAttribute("selectedSpeciality", canonicalSpeciality);
        request.setAttribute("searchQuery", query);
        request.getRequestDispatcher("doctors.jsp").forward(request, response);
    }
}
