import React, { useEffect, useState } from "react";
import axios from "axios";
import { useNavigate } from "react-router-dom"; // ✅ Import useNavigate

interface Product {
  name: string;
  finalPrice: number;
  stockQuantity: number;
  category: string;
  createdAt: string;
}

const ProductList: React.FC = () => {
  const [products, setProducts] = useState<Product[]>([]);
  const [search, setSearch] = useState<string>("");
  const navigate = useNavigate(); // ✅ Initialize navigate

  useEffect(() => {
    axios
      .get("http://localhost:8080/products")
      .then((res) => setProducts(res.data.content))
      .catch((err) => console.error(err));
  }, []);

  const filteredProducts = products.filter((p) =>
    p.name.toLowerCase().includes(search.toLowerCase())
  );

  return (
    <div className="sm:p-6 shadow-md max-w-4xl mx-auto p-4 relative">
      <div className="flex flex-col sm:flex-row justify-between items-start sm:items-center mb-4 gap-4">
        <input
          type="text"
          placeholder="Search products..."
          className="border p-2 rounded w-full sm:w-1/3"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button
          className="bg-white text-chair-primary border border-chair-primary hover:text-chair-primary hover:bg-chair-primary hover:text-white px-4 py-2 rounded w-full sm:w-auto"
          onClick={() => navigate("addproducts")}
        >
          Add New Product
        </button>
      </div>

      {/* Responsive Table Wrapper */}
      <div className="overflow-x-auto">
        <table className="min-w-full text-sm border border-gray-200">
          <thead>
            <tr className="bg-gray-100 text-gray-700">
              <th className="p-3 border">Product Name</th>
              <th className="p-3 border">Price</th>
              <th className="p-3 border">Stock</th>
              <th className="p-3 border">Category</th>
              <th className="p-3 border">Date</th>
              <th className="p-3 border">Actions</th>
            </tr>
          </thead>
          <tbody>
            {filteredProducts.map((p, index) => (
              <tr key={index} className="hover:bg-gray-50">
                <td className="p-3 border">{p.name}</td>
                <td className="p-3 border">${p.finalPrice}</td>
                <td className="p-3 border">
                  <span
                    className={
                      p.stockQuantity > 0 ? "text-green-600" : "text-red-600"
                    }
                  >
                    {p.stockQuantity > 0 ? "In Stock" : "Out of Stock"}
                  </span>
                </td>
                <td className="p-3 border">{p.category}</td>
                <td className="p-3 border">
                  {new Date(p.createdAt).toLocaleDateString()}
                </td>
                <td className="p-3 border whitespace-nowrap">
                  <button className="text-chair-primary mr-3">Edit</button>
                  <button className="text-red-600">Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );

};

export default ProductList;
