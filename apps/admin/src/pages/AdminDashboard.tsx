import { useState } from "react";
import { Menu, LogOut } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import Logo from "@/components/Logo";
import LogoDark from "@/components/LogoDark";

const AdminDashboard = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);

  const toggleSidebar = () => setSidebarOpen(!sidebarOpen);
  const handleLogout = () => {
    // TODO: Add actual logout logic
    console.log("User logged out");
  };

  return (
    <div className="flex min-h-screen bg-gray-50 w-full">
      {/* Sidebar for desktop */}
      <aside className="hidden md:flex md:flex-col w-67 bg-chair-primary text-white px-6 py-8 justify-between">
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4">
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Dashboard
            </Button>        
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Manage Users
            </Button>
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Settings
            </Button>
          </nav>
        </div>
        <Button
          variant="ghost"
          className="w-full justify-start text-white hover:bg-white hover:text-chair-primary"
          onClick={handleLogout}
        >
          <LogOut className="mr-2 h-5 w-5" />
          Logout
        </Button>
      </aside>

      {/* Sidebar for mobile/tablet */}
      <div
        className={`fixed top-0 left-0 h-full w-67 z-40 bg-chair-primary text-white px-6 py-8 transition-transform transform flex flex-col justify-between ${sidebarOpen ? "translate-x-0" : "-translate-x-full"
          } md:hidden`}
      >
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4">
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Dashboard
            </Button>
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Manage Users
            </Button>
            <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary">
              Settings
            </Button>
          </nav>
        </div>
        <Button
          variant="ghost"
          className="w-full justify-start text-white hover:bg-white hover:text-chair-primary"
          onClick={handleLogout}
        >
          <LogOut className="mr-2 h-5 w-5" />
          Logout
        </Button>
      </div>

      {/* Main content */}
      <div className="flex-1 flex flex-col">
        {/* Top bar */}
        <header className="flex items-center justify-between bg-white border-b p-4 shadow-sm md:hidden">
          <div className="flex items-center gap-2">
            <Button variant="ghost" size="icon" onClick={toggleSidebar}>
              <Menu className="h-6 w-6 text-chair-primary" />
            </Button>
            <Logo />
          </div>
        </header>

        {/* Dashboard content */}
        <main className="flex-1 p-4 md:p-8">
          <div className="container max-w-7xl mx-auto">
            <Card className="shadow-md">
              <CardHeader>
                <CardTitle className="text-lg md:text-xl font-semibold">Admin Dashboard</CardTitle>
              </CardHeader>
              <CardContent>
                <p className="text-sm text-muted-foreground">
                  Welcome to your admin panel. Use the sidebar to manage content.
                </p>
              </CardContent>
            </Card>
          </div>
        </main>
      </div>
    </div>
  );
};

export default AdminDashboard;
