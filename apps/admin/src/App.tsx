import { Toaster } from "@/components/ui/toaster";
import { Toaster as Sonner } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter as Router, Routes, Route, Navigate } from "react-router-dom";
import { StoreProvider } from "./providers/StoreProvider";
import { AuthProvider, useAuth } from "./contexts/AuthContext";
import ProtectedRoute from "./components/ProtectedRoute";
import UserLayout from "./layouts/UserLayout";
import AdminLayout from "./layouts/AdminLayout";

// User Pages
import Index from "./pages/Index";
import NotFound from "./pages/NotFound";
import Login from "./pages/Login";
import Register from "./pages/Register";
import ForgotPassword from "./pages/ForgotPassword";
import Verify from "./pages/Verify";
import ResetPassword from "./pages/ResetPassword";
import UserPortal from "./pages/user/UserPortal";
import AboutUs from "./pages/AboutUs";
import Contact from "./pages/Contact";
import ProductListing from "./pages/user/ProductListing";
import ProductDetails from "./pages/user/ProductDetails";

// Admin Pages
import AdminDashboard from "./pages/admin/AdminDashboard";
import AddProducts from "./pages/admin/AddProducts"
import Drivers from './pages/admin/Drivers';
import Pincodes from './pages/admin/Pincodes';
import EditAbout from './pages/admin/EditAbout';
import EditContact from './pages/admin/EditContact';
import EditProductList from "./pages/admin/EditProductList";

const queryClient = new QueryClient();

const DashboardContent = () => (
  <div className="p-4">
    <h1 className="text-2xl font-bold mb-4">Welcome to Admin Dashboard</h1>
    <p>Select a section from the sidebar to manage your content.</p>
  </div>
);

// Role-based redirect component
const RoleBasedRedirect = () => {
  const { isAdmin } = useAuth();
  return <Navigate to={isAdmin ? "/admin/dashboard" : "/user-portal"} replace />;
};

const App = () => {
  return (
    <QueryClientProvider client={queryClient}>
      <TooltipProvider>
        <AuthProvider>
          <StoreProvider>
            <Toaster />
            <Sonner />
            <Router>
              <Routes>
                {/* Auth Routes */}
                <Route path="/signin" element={<Login />} />
                <Route path="/signup" element={<Register />} />
                <Route path="/forgot-password" element={<ForgotPassword />} />
                <Route path="/auth/verify" element={<Verify />} />
                <Route path="/auth/reset-password" element={<ResetPassword />} />

                {/* Public Routes with UserLayout */}
                <Route element={<UserLayout />}>
                  <Route path="/" element={<Index />} />
                  <Route path="/about" element={<AboutUs />} />
                  <Route path="/contact" element={<Contact />} />
                  <Route path="/products" element={<ProductListing />} />
                  <Route path="/products/:productId" element={<ProductDetails />} />
                </Route>

                {/* Protected User Routes */}
                <Route element={<ProtectedRoute><UserLayout /></ProtectedRoute>}>
                  <Route path="/user-portal" element={<UserPortal />} />
                </Route>

                {/* Protected Admin Routes */}
                <Route path="/admin" element={
                  <ProtectedRoute requireAdmin>
                    <AdminLayout />
                  </ProtectedRoute>
                }>
                  <Route index element={<Navigate to="dashboard" replace />} />
                  <Route path="dashboard" element={<DashboardContent />} />
                  <Route path="about" element={<EditAbout />} />
                  <Route path="products" element={<EditProductList />} />
                  <Route path="products/addproducts" element={<AddProducts/>} />
                  <Route path="drivers" element={<Drivers />} />
                  <Route path="pincode" element={<Pincodes />} />
                  <Route path="contact" element={<EditContact />} />
                </Route>

                {/* Redirect root to appropriate dashboard based on role */}
                <Route path="/" element={
                  <ProtectedRoute>
                    <RoleBasedRedirect />
                  </ProtectedRoute>
                } />

                {/* 404 Route */}
                <Route path="*" element={<NotFound />} />
              </Routes>
            </Router>
          </StoreProvider>
        </AuthProvider>
      </TooltipProvider>
    </QueryClientProvider>
  );
};

export default App;
