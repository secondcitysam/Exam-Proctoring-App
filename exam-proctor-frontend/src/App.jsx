// src/App.jsx
import { Routes, Route, Navigate, Link } from "react-router-dom";
import { AuthProvider } from "./context/AuthContext";
import PrivateRoute from "./components/PrivateRoute";

import Login from "./pages/Login";
import RegisterStep1 from "./pages/RegisterStep1";
import AdminStep2 from "./pages/AdminStep2";
import StudentStep2 from "./pages/StudentStep2";
import StudentHome from "./pages/StudentHome";

import AdminHome from "./pages/admin/AdminHome";
import Departments from "./pages/admin/Departments";
import Subjects from "./pages/admin/Subjects";
import Tests from "./pages/admin/Tests";
import Questions from "./pages/admin/Questions";
import Reports from "./pages/admin/Reports";

import StudentExam from "./pages/student/StudentExam";
import StudentTakeExam from "./pages/student/StudentTakeExam";


export default function App() {
  return (
    <AuthProvider>

      <Routes>
        {/* Public */}
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<RegisterStep1 />} />

        {/* Step-2 */}
        <Route
          path="/register/admin/step2"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><AdminStep2 /></PrivateRoute>}
        />
        <Route
          path="/register/student/step2"
          element={<PrivateRoute roles={["ROLE_STUDENT"]}><StudentStep2 /></PrivateRoute>}
        />

        {/* Student */}
        <Route
          path="/student/home"
          element={<PrivateRoute roles={["ROLE_STUDENT"]}><StudentHome /></PrivateRoute>}
        />
        <Route
          path="/student/exams/:testId"
          element={<PrivateRoute roles={["ROLE_STUDENT"]}><StudentExam /></PrivateRoute>}
        />
        <Route
          path="/student/exams/:testId/take"
          element={<PrivateRoute roles={["ROLE_STUDENT"]}><StudentTakeExam /></PrivateRoute>}
        />

        {/* Admin */}
        <Route
          path="/admin/home"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><AdminHome /></PrivateRoute>}
        />
        <Route
          path="/admin/departments"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><Departments /></PrivateRoute>}
        />
        <Route
          path="/admin/subjects"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><Subjects /></PrivateRoute>}
        />
        <Route
          path="/admin/tests"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><Tests /></PrivateRoute>}
        />
        <Route
          path="/admin/questions"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><Questions /></PrivateRoute>}
        />
        <Route
          path="/admin/reports"
          element={<PrivateRoute roles={["ROLE_ADMIN"]}><Reports /></PrivateRoute>}
        />

        {/* Default */}
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    </AuthProvider>
  );
}
