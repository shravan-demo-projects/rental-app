import { useEffect, useState } from "react";
import { Menu, LogOut } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import Logo from "@/components/Logo";
import { useNavigate } from 'react-router-dom';
import LogoDark from "@/components/LogoDark";
import EditContact from "./AdminDashboard/EditContact";
import EditAbout from "./AdminDashboard/EditAbout";

const AdminDashboard = () => {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [activeModule, setActiveModule] = useState("dashboard");

  const [aboutText, setAboutText] = useState("");
  const [imageUrl, setImageUrl] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [isError, setIsError] = useState(false);


  const [products, setProducts] = useState([{ id: 1, name: "Chair", price: 200 }, { id: 2, name: "Table", price: 350 }]);
  const [drivers, setDrivers] = useState([{ id: 1, name: "Alice" }, { id: 2, name: "Bob" }]);
  const [newPincode, setNewPincode] = useState("");
  const [pincodeList, setPincodeList] = useState([{ id: 1, code: "500001" }]);
  const [newProductName, setNewProductName] = useState("");
  const [newProductPrice, setNewProductPrice] = useState("");
  const [newDriverName, setNewDriverName] = useState("");

  const [fields, setFields] = useState([]); // dynamic custom fields
  const [showAddFieldForm, setShowAddFieldForm] = useState(false);
  const [newLabel, setNewLabel] = useState("");
  const [newType, setNewType] = useState("text");
  const [newRequired, setNewRequired] = useState(false);

  const [title, setTitle] = useState("");
  const [subtitle, setSubtitle] = useState("");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [address, setAddress] = useState("");
  const [googleMap, setGoogleMap] = useState("");


  const toggleSidebar = () => setSidebarOpen(!sidebarOpen);
  const navigate = useNavigate();
  {/*useEffect(() => {
    fetch("http://localhost:8080/admin/contact-us")
      .then((res) => res.json())
      .then((data) => {
        setTitle(data.title || "");
        setSubtitle(data.subtitle || "");
        setEmail(data.email || "");
        setPhone(data.phone || "");
        setAddress(data.address || "");
        setGoogleMap(data.googleMap || "");
        setFields(data.formFields || []);
      })
      .catch((error) => {
        console.error("Failed to fetch contact info:", error);
      });
  }, []);*/}

  const handleSave = async () => {
  const token = localStorage.getItem("token");

  const data = {
    title: title || "Contact Us",
    subtitle: subtitle || "We'd love to hear from you.",
    email: email || "",
    phone: phone || "",
    address: address || "",
    formFields: fields.map((field, index) => ({
      label: field.label,
      fieldName: field.label.toLowerCase().replace(/\s+/g, ""),
      inputType: field.type,
      required: field.required ?? false,
      displayOrder: field.displayOrder ?? index + 1,
    })),
  };

  const url = `${import.meta.env.VITE_API_BASE_URL}/admin/contact-us`;

  const headers = {
    "Content-Type": "application/json",
    "Authorization": `Bearer ${token}`,
  };

  try {
    // Try POST first
    const postRes = await fetch(url, {
      method: "POST",
      headers,
      body: JSON.stringify(data),
    });

    if (postRes.ok) {
      alert("Saved successfully (POST)!");
      return;
    }

    // If POST fails with 409 Conflict, attempt PUT
    if (postRes.status === 409) {
      const putRes = await fetch(url, {
        method: "PUT",
        headers,
        body: JSON.stringify(data),
      });

      if (putRes.ok) {
        alert("Updated successfully (PUT)!");
      } else {
        alert("PUT failed. Status: " + putRes.status);
      }
    } else {
      alert("POST failed. Status: " + postRes.status);
    }
  } catch (error) {
    console.error("Error during save:", error);
    alert("An unexpected error occurred.");
  }
};


  const handleSaveAbout = async () => {
  setLoading(true);
  setMessage("");
  setIsError(false);

  const token = localStorage.getItem("token");

  const data = {
    title,
    description: aboutText,
    imageUrl,
  };

  const url = `${import.meta.env.VITE_API_BASE_URL}/admin/about-us`;

  const headers = {
    "Content-Type": "application/json",
    "Authorization": `Bearer ${token}`,
  };

  try {
    // Try POST first
    const postRes = await fetch(url, {
      method: "POST",
      headers,
      body: JSON.stringify(data),
    });

    if (postRes.ok) {
      // Successfully created, no message needed
      return;
    }

    // If POST fails with 409, silently fallback to PUT
    if (postRes.status === 409) {
      const putRes = await fetch(url, {
        method: "PUT",
        headers,
        body: JSON.stringify(data),
      });

      if (putRes.ok) {
        // Successfully updated, no message needed
        return;
      }
      // If PUT fails, you can log error silently if you want
      console.error("PUT failed with status:", putRes.status);
      return;
    }

    // For other POST errors, silently log
    console.error("POST failed with status:", postRes.status);
  } catch (error) {
    console.error("Unexpected error:", error);
  } finally {
    setLoading(false);
  }
};



  const handleLogout = () => {
    // Remove the token from localStorage
    localStorage.removeItem('token');
    
    // Navigate to the login page
    navigate('/signin');
  };

  const renderModule = () => {
    switch (activeModule) {
      case "about":
        return <EditAbout/>;
      case "products":
        return (
          <Card className="shadow-md">
            <CardHeader>
              <CardTitle>Manage Products</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="mb-4">
                <input
                  type="text"
                  placeholder="Product Name"
                  className="border p-2 mr-2 rounded"
                  value={newProductName}
                  onChange={(e) => setNewProductName(e.target.value)}
                />
                <input
                  type="number"
                  placeholder="Price"
                  className="border p-2 mr-2 rounded"
                  value={newProductPrice}
                  onChange={(e) => setNewProductPrice(e.target.value)}
                />
                <Button
                  onClick={() => {
                    if (newProductName && newProductPrice) {
                      setProducts([...products, { id: Date.now(), name: newProductName, price: parseFloat(newProductPrice) }]);
                      setNewProductName("");
                      setNewProductPrice("");
                    }
                  }}
                  className="px-4 py-2 border border-chair-secondary bg-white hover:bg-chair-secondary hover:text-white text-chair-secondary rounded transition"
                >
                  Add Product
                </Button>
              </div>
              <table className="w-full border-collapse border border-gray-300">
                <thead>
                  <tr>
                    <th className="border border-gray-300 px-2 py-1">Name</th>
                    <th className="border border-gray-300 px-2 py-1">Price</th>
                    <th className="border border-gray-300 px-2 py-1">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {products.map((product) => (
                    <tr key={product.id}>
                      <td className="border border-gray-300 px-2 py-1">{product.name}</td>
                      <td className="border border-gray-300 px-2 py-1">${product.price}</td>
                      <td className="border border-gray-300 px-2 py-1 flex justify-center items-center">
                        <Button
                          onClick={() => setProducts(products.filter((p) => p.id !== product.id))}
                          className="px-5 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
                        >
                          Delete
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        );
      case "drivers":
        return (
          <Card className="shadow-md">
            <CardHeader>
              <CardTitle>Manage Drivers</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="mb-4">
                <input
                  type="text"
                  placeholder="Driver Name"
                  className="border p-2 mr-2 rounded"
                  value={newDriverName}
                  onChange={(e) => setNewDriverName(e.target.value)}
                />
                <Button
                  onClick={() => {
                    if (newDriverName) {
                      setDrivers([...drivers, { id: Date.now(), name: newDriverName }]);
                      setNewDriverName("");
                    }
                  }}
                  className="px-4 py-2 border border-chair-secondary bg-white hover:bg-chair-secondary hover:text-white text-chair-secondary rounded transition"
                >
                  Add Driver
                </Button>
              </div>
              <table className="w-full border-collapse border border-gray-300">
                <thead>
                  <tr>
                    <th className="border border-gray-300 px-2 py-1">Name</th>
                    <th className="border border-gray-300 px-2 py-1">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {drivers.map((driver) => (
                    <tr key={driver.id}>
                      <td className="border border-gray-300 px-2 py-1">{driver.name}</td>
                      <td className="border border-gray-300 px-2 py-1 flex justify-center items-center"> 
                        <Button
                          onClick={() => setDrivers(drivers.filter((d) => d.id !== driver.id))}
                          className="px-5 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
                        >
                          Delete
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        );
      case "pincode":
        return (
          <Card className="shadow-md">
            <CardHeader>
              <CardTitle>Manage Delivery Pincodes</CardTitle>
            </CardHeader>
            <CardContent>
              <div className="mb-4">
                <input
                  type="text"
                  placeholder="New Pincode"
                  className="border p-2 mr-2 rounded"
                  value={newPincode}
                  onChange={(e) => setNewPincode(e.target.value)}
                />
                <Button
                  onClick={() => {
                    if (newPincode) {
                      setPincodeList([...pincodeList, { id: Date.now(), code: newPincode }]);
                      setNewPincode("");
                    }
                  }}
                  className="px-4 py-2 border border-chair-secondary bg-white hover:bg-chair-secondary hover:text-white text-chair-secondary rounded transition"
                >
                  Add Pincode
                </Button>
              </div>
              <table className="w-full border-collapse border border-gray-300">
                <thead>
                  <tr>
                    <th className="border border-gray-300 px-2 py-1">Pincode</th>
                    <th className="border border-gray-300 px-2 py-1">Action</th>
                  </tr>
                </thead>
                <tbody>
                  {pincodeList.map((item) => (
                    <tr key={item.id}>
                      <td className="border border-gray-300 px-2 py-1">{item.code}</td>
                      <td className="border border-gray-300 px-2 py-1 flex justify-center items-center">
                        <Button
                          onClick={() => setPincodeList(pincodeList.filter((p) => p.id !== item.id))}
                          className="px-5 py-1 bg-white border border-chair-primary text-chair-primary hover:bg-chair-primary hover:text-white rounded transition"
                        >
                          Delete
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </CardContent>
          </Card>
        );

      case "contact":
        return <EditContact/>;

      default:
        return (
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
        );
    }
  };

  return (
    <div className="flex min-h-screen bg-gray-50 w-full">
      {/* Sidebar for desktop */}
      <aside className="hidden md:flex md:flex-col  bg-chair-primary text-white px-6 py-8 justify-between">
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4 flex flex-col">
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => setActiveModule("dashboard")}>Dashboard</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => setActiveModule("about")}>About Us</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => setActiveModule("products")}>Manage Products</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => setActiveModule("drivers")}>Manage Drivers</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => setActiveModule("pincode")}>Pincode</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("contact");setSidebarOpen(false);}}>Contact</Button>
          </nav>
        </div>
        <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={handleLogout}>
          <LogOut className="mr-2 h-5 w-5" /> Logout
        </Button>
      </aside>

      {/* Sidebar for mobile/tablet */}
      <div className={`fixed top-0 left-0 h-full z-40 bg-chair-primary text-white px-6 py-8 transition-transform transform flex flex-col justify-between ${sidebarOpen ? "translate-x-0" : "-translate-x-full"} md:hidden`}>
        <div>
          <div className="mb-8 flex items-center justify-center">
            <LogoDark />
          </div>
          <nav className="space-y-4 flex flex-col">
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("dashboard");setSidebarOpen(false);}}>Dashboard</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("about");setSidebarOpen(false);}}>About Us</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("products");setSidebarOpen(false);}}>Manage Products</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("drivers");setSidebarOpen(false);}}>Manage Drivers</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("pincode");setSidebarOpen(false);}}>Pincode</Button>
            <Button variant="ghost" className=" justify-start text-white hover:bg-white hover:text-chair-primary" onClick={() => {setActiveModule("contact");setSidebarOpen(false);}}>Contact</Button>
          </nav>
        </div>
        <Button variant="ghost" className="w-full justify-start text-white hover:bg-white hover:text-chair-primary" onClick={handleLogout}>
          <LogOut className="mr-2 h-5 w-5" /> Logout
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
            {renderModule()}
          </div>
        </main>
      </div>
    </div>
  );
};

export default AdminDashboard;