// src/pages/Verify.tsx
import React, { useEffect, useState } from "react";
import { useLocation, Link } from "react-router-dom";
import axios from "axios";
import { useToast } from "@/components/ui/use-toast";

const Verify: React.FC = () => {
  const { toast } = useToast();
  const location = useLocation();
  const [status, setStatus] = useState<"loading" | "success" | "error">("loading");

  const token = new URLSearchParams(location.search).get("token");

  useEffect(() => {
    if (!token) {
      setStatus("error");
      toast({
        title: "Invalid request",
        description: "No token provided in the URL.",
        variant: "destructive",
      });
      return;
    }

    // axios
    //   .get(`http://localhost:8080/auth/verify?token=${token}`)
    //   .then(() => {
    //     setStatus("success");
    //     toast({
    //       title: "Email Verified",
    //       description: "Your account has been verified. You can now log in.",
    //     });
    //   })
    //   .catch(() => {
    //     setStatus("error");
    //     toast({
    //       title: "Verification failed",
    //       description: "Invalid or expired token.",
    //       variant: "destructive",
    //     });
    //   });

      axios
      .get(`http://localhost:8080/auth/verify-token?token=${token}`)
      .then(() => {
        setStatus("success");
        toast({
          title: "Email Verified",
          description: "Your account has been verified. You can now log in.",
        });
      })
      .catch(() => {
        setStatus("error");
        toast({
          title: "Verification failed",
          description: "Invalid or expired token.",
          variant: "destructive",
        });
      });


  }, [token]);

  return (
    <div className="min-h-screen flex flex-col justify-center items-center">
      {status === "loading" && <p>Verifying your email...</p>}
      {status === "success" && (
        <div className="text-center space-y-4">
          <h1 className="text-2xl font-bold text-green-600">Verification Successful!</h1>
          <p>You can now log in to your account.</p>
          <Link to="/signin" className="text-blue-600 hover:underline">
            Go to Login
          </Link>
        </div>
      )}
      {status === "error" && (
        <div className="text-center space-y-4">
          <h1 className="text-2xl font-bold text-red-600">Verification Failed</h1>
          <p>Something went wrong. Please try again or contact support.</p>
        </div>
      )}
    </div>
  );
};

export default Verify;
