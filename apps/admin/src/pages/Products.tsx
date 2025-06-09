// src/pages/ProductDetails.tsx
import React from "react";
import { useParams, useNavigate } from "react-router-dom";
import Header from "./Header";
import Footer from "./Footer";

interface Product {
  productId: number;
  name: string;
  description: string;
  price: number;
  image: string;
  specifications: string[];
}

const products: Product[] = [
  {
    productId: 1,
    name: "Standard Wheelchair",
    description: "A reliable manual wheelchair suitable for everyday use.",
    price: 15,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065280_left-1-768x768.jpg",
    specifications: ["Manual operation", "Foldable", "Comfortable seat"]
  },
  {
    productId: 2,
    name: "Electric Wheelchair",
    description: "A comfortable electric wheelchair with rechargeable battery.",
    price: 40,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
    specifications: ["Electric powered", "Rechargeable battery", "Joystick control"]
  },
  {
    productId: 3,
    name: "Folding Wheelchair",
    description: "A compact folding wheelchair for easy transport.",
    price: 20,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/picture-1-247x296.png",
    specifications: ["Portable", "Lightweight", "Compact design"]
  },
  {
    productId: 4,
    name: "Heavy Duty Wheelchair",
    description: "Designed for bariatric patients requiring extra support.",
    price: 50,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/03/Essential-knee-walkers-280x280-1-247x280.jpg",
    specifications: ["Extra wide seat", "High weight capacity", "Durable frame"]
  },
  {
    productId: 5,
    name: "Pediatric Wheelchair",
    description: "A wheelchair tailored for children with mobility needs.",
    price: 25,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1073638_left-1-247x296.jpg",
    specifications: ["Child-sized", "Adjustable footrest", "Bright colors"]
  },
  {
    productId: 6,
    name: "Transport Chair",
    description: "A lightweight transport chair for short-distance use.",
    price: 10,
    image: "https://rental.ritewaymed.com/wp-content/uploads/2025/02/1065270_right-1-247x296.jpg",
    specifications: ["Light frame", "Easy to carry", "Ideal for travel"]
  }
];

const ProductDetails = () => {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();

  const product = products.find(p => p.productId === Number(productId));

  if (!product) {
    return (
      <>
        <Header />
        <div className="p-10 text-center">Product not found.</div>
        <Footer />
      </>
    );
  }

  return (
    <>
      <Header />
      <main className="max-w-6xl mx-auto mt-[80px] px-4 py-8 grid grid-cols-1 md:grid-cols-2 gap-8">
        <div className="flex justify-center items-start">
          <img
            src={product.image}
            alt={product.name}
            className="w-full max-w-md rounded-lg shadow-lg"
          />
        </div>
        <div className="flex flex-col justify-between">
          <div>
            <h1 className="text-3xl font-semibold mb-2">{product.name}</h1>
            <p className="text-lg text-gray-700 mb-4">{product.description}</p>
            <p className="text-xl font-bold text-chair-secondary mb-4">₹{product.price}/day</p>

            <h2 className="text-lg font-semibold mb-2">Specifications:</h2>
            <ul className="list-disc list-inside text-sm text-gray-600 space-y-1 mb-6">
              {product.specifications.map((spec, idx) => (
                <li key={idx}>{spec}</li>
              ))}
            </ul>
          </div>

          <div className="flex gap-4">
            <button
              onClick={() => alert("Proceed to Rent")}
              className="rounded-sm px-6 py-3 bg-chair-primary text-white hover:bg-chair-dark"
            >
              Rent Now
            </button>
            <button
              onClick={() => navigate(-1)}
              className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white rounded-sm px-6 py-3 border"
            >
              Back
            </button>
          </div>
        </div>
      </main>
      <Footer />
    </>
  );
};

export default ProductDetails;
