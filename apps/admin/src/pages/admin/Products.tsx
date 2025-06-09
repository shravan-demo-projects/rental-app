import { useState } from "react";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { Button } from "@/components/ui/button";

const Products = () => {
  const [products, setProducts] = useState([{ id: 1, name: "Chair", price: 200 }, { id: 2, name: "Table", price: 350 }]);
  const [newProductName, setNewProductName] = useState("");
  const [newProductPrice, setNewProductPrice] = useState("");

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
};

export default Products; 