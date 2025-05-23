
import { Toaster } from "@/components/ui/toaster";
import { Toaster as Sonner } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { BrowserRouter, Routes, Route } from "react-router-dom";
import Index from "./pages/Index";
import NotFound from "./pages/NotFound";
import Login from "./pages/Login";
import Register from "./pages/Register";
import ForgotPassword from "./pages/ForgotPassword";
import Verify from "./pages/Verify";
import ResetPassword from "./pages/ResetPassword";
import UserPortal from "./pages/UserPortal";
import AdminDashboard from "./pages/AdminDashboard";
import AboutUs from "./pages/AboutUs";
import Contact from "./pages/Contact";
import ProductListing from "./pages/ProductListing";
import ProductDetails from "./pages/ProductDetails";

const queryClient = new QueryClient();

const App = () => (
  <QueryClientProvider client={queryClient}>
    <TooltipProvider>
      <Toaster />
      <Sonner />
      <BrowserRouter>
        <div className="min-h-screen w-full flex flex-col bg-white text-black">
          <Routes>
            <Route path="/" element={<Index />} />
            <Route path="/signin" element={<Login />} />
            <Route path="/signup" element={<Register />} />
            <Route path="/about" element={<AboutUs/>} />
            <Route path="/contact" element={<Contact/>} />
            <Route path="/forgot-password" element={<ForgotPassword />} />
            <Route path="/auth/verify" element={<Verify/>} />
            <Route path="/auth/reset-password" element={<ResetPassword/>} /> 
            <Route path="/user-portal" element={<UserPortal/>} /> 
            <Route path="/admin/dashboard" element={<AdminDashboard/>} />
            <Route path="/products" element={<ProductListing />} />
            <Route path="/products/:productId" element={<ProductDetails />} />

            {/* ADD ALL CUSTOM ROUTES ABOVE THE CATCH-ALL "*" ROUTE */}
            <Route path="*" element={<NotFound />} />
          </Routes>
        </div>
      </BrowserRouter>
    </TooltipProvider>
  </QueryClientProvider>
);

export default App;
